package com.peach.redis.manager;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.peach.redis.config.MultiCacheConfig;
import com.peach.redis.constant.MultiCacheConstant;
import com.peach.redis.listener.CacheMessage;
import com.peach.redis.listener.CacheMessageCodec;
import com.peach.redis.spi.CachePolicyProvider.Policy;
import io.micrometer.core.instrument.Metrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache.ValueWrapper;
import org.springframework.cache.support.SimpleValueWrapper;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;

/**
 * 按业务范围分槽。加载资格与数据同索引，失效原子撤销资格，超时的回源只能返回给原请求。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Slf4j
final class CacheStore {
    private static final String READ = """
            if redis.call('exists',KEYS[2])==1 then return nil end
            local v=redis.call('get',KEYS[3])
            if v then return redis.call('pttl',KEYS[3])..':'..v end
            """;
    private static final String INDEX = """
            local function track(k,ttl)
              local t=redis.call('time')
              local now=t[1]*1000+math.floor(t[2]/1000)
              local expired=redis.call('zrangebyscore',KEYS[1],0,now,'LIMIT',0,64)
              for _,x in ipairs(expired) do redis.call('zrem',KEYS[1],x) end
              redis.call('zadd',KEYS[1],now+ttl,k)
              if redis.call('pttl',KEYS[1])<ttl then redis.call('pexpire',KEYS[1],ttl+60000) end
            end
            """;
    private static final String CLAIM = INDEX + """
            if redis.call('exists',KEYS[2],KEYS[3])>0 then return 0 end
            if not redis.call('set',KEYS[4],ARGV[1],'NX','PX',30000) then return 0 end
            track(KEYS[4],30000)
            return 1
            """;
    private static final String WRITE = INDEX + """
            if redis.call('exists',KEYS[2])==1 then return redis.error_reply('Cache clearing') end
            if ARGV[1]~='' and redis.call('get',KEYS[4])~=ARGV[1] then return nil end
            if ARGV[2]=='nx' then
              local old=redis.call('get',KEYS[3])
              if old then return old end
            end
            redis.call('del',KEYS[4])
            redis.call('zrem',KEYS[1],KEYS[4])
            if ARGV[2]=='release' then return nil end
            local ttl=tonumber(ARGV[3])
            redis.call('psetex',KEYS[3],ttl,ARGV[4])
            track(KEYS[3],ttl)
            if ARGV[1]=='' then redis.call('publish',ARGV[5],ARGV[6]) end
            return nil
            """;
    private static final String EVICT = """
            local n=redis.call('unlink',KEYS[3],KEYS[4])
            redis.call('zrem',KEYS[1],KEYS[3],KEYS[4])
            redis.call('publish',ARGV[1],ARGV[2])
            return n
            """;
    private static final String CLEAR = """
            if redis.call('exists',KEYS[2])==0 and redis.call('zcard',KEYS[1])>128 then
              redis.call('publish',ARGV[1],ARGV[2])
            end
            local keys=redis.call('zrange',KEYS[1],0,127)
            for _,k in ipairs(keys) do
              if string.sub(k,1,string.len(ARGV[3]))~=ARGV[3] then return redis.error_reply('Invalid cache index') end
              redis.call('unlink',k)
              redis.call('zrem',KEYS[1],k)
            end
            if redis.call('zcard',KEYS[1])>0 then
              redis.call('set',KEYS[2],'1','PX',30000)
              return -1
            end
            redis.call('del',KEYS[2])
            redis.call('publish',ARGV[1],ARGV[2])
            return #keys
            """;
    private static final byte[] TOPIC = bytes(MultiCacheConstant.CACHE_MESSAGE_TOPIC);
    private final RedisTemplate<?, ?> redis;
    private final RedisSerializer<Object> serializer;
    private final String application;
    private final java.util.List<com.peach.redis.spi.CachePolicyProvider> providers;
    private final CacheInvalidations events;
    private final long jitter;
    private final ConcurrentCacheLoads loads = new ConcurrentCacheLoads();
    private final com.github.benmanes.caffeine.cache.Cache<String, Entry> local;
    private final Set<Read> reads = ConcurrentHashMap.newKeySet();

    // L1 持有原始结果和保守的单调时钟截止时间。
    private record Entry(ValueWrapper result, long deadline) {
    }

    // 仅在 Redis 读取期间登记，失效时撤销本地回填权。
    private static final class Read {
        private final String key;

        private Read(String key) {
            this.key = key;
        }
    }

    @SuppressWarnings("unchecked")
    CacheStore(RedisTemplate<?, ?> redis, MultiCacheConfig config, String application, CacheInvalidations events,
               java.util.List<com.peach.redis.spi.CachePolicyProvider> providers) {
        this.providers = providers;
        this.redis = redis;
        this.application = application;
        this.events = events;
        this.serializer = (RedisSerializer<Object>) redis.getValueSerializer();
        this.jitter = config.getRedis().getJitter().toMillis();
        if (jitter < 0 || application.isBlank()) {
            throw new IllegalArgumentException("Invalid cache namespace or jitter");
        }
        this.local = Caffeine.newBuilder().maximumSize(config.getLocal().getMaximumSize()).build();
    }

    private String scope(String name) {
        String owner = application;
        for (var provider : providers) {
            owner = provider.application(name, owner);
        }
        return digest(owner.length() + ":" + owner + name);
    }

    private static String id(Object key) {
        return digest(key.getClass().getName() + ":" + key);
    }

    private static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes(value)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static String prefix(String scope) {
        return "peach:cache:{" + scope + "}:";
    }

    private <T> T execute(String scope, String id, String lua, ReturnType type, byte[]... args) {
        String base = prefix(scope);
        byte[][] params = new byte[4 + args.length][];
        params[0] = bytes(base + "index");
        params[1] = bytes(base + "clearing");
        params[2] = bytes(base + "entry:data:" + id);
        params[3] = bytes(base + "entry:lease:" + id);
        System.arraycopy(args, 0, params, 4, args.length);
        return redis.execute((RedisCallback<T>) connection ->
                connection.scriptingCommands().eval(bytes(lua), type, 4, params));
    }

    ValueWrapper lookup(String name, Object key, Policy policy) {
        String scope = scope(name);
        String id = id(key);
        String address = scope + ":" + id;
        Entry hit = local.getIfPresent(address);
        if (hit != null && System.nanoTime() < hit.deadline()) {
            Metrics.counter("peach.cache.lookup", "result", "l1").increment();
            return hit.result();
        }
        Read pending = new Read(address);
        reads.add(pending);
        long start = System.nanoTime();
        try {
            byte[] raw = execute(scope, id, READ, ReturnType.VALUE);
            if (raw == null) {
                Metrics.counter("peach.cache.lookup", "result", "miss").increment();
                return null;
            }
            int split = 0;
            while (raw[split] != ':') {
                split++;
            }
            long ttl = Long.parseLong(new String(raw, 0, split, StandardCharsets.US_ASCII));
            ValueWrapper result = decode(Arrays.copyOfRange(raw, split + 1, raw.length));
            long deadline = start + TimeUnit.MILLISECONDS.toNanos(Math.min(ttl, policy.localTtl().toMillis()));
            synchronized (this) {
                if (!reads.remove(pending)) {
                    return null;
                }
                if (deadline > System.nanoTime()) {
                    local.put(address, new Entry(result, deadline));
                }
            }
            Metrics.counter("peach.cache.lookup", "result", "l2").increment();
            return result;
        } catch (RuntimeException failure) {
            unavailable(failure);
            return null;
        } finally {
            reads.remove(pending);
        }
    }

    synchronized void invalidateLocal(String scope, String id) {
        loads.detach(scope, id);
        if (scope == null) {
            reads.clear();
            local.invalidateAll();
        } else if (id == null) {
            String prefix = scope + ":";
            reads.removeIf(read -> read.key.startsWith(prefix));
            local.asMap().keySet().removeIf(key -> key.startsWith(prefix));
        } else {
            String address = scope + ":" + id;
            reads.removeIf(read -> read.key.equals(address));
            local.invalidate(address);
        }
    }

    private void unavailable(RuntimeException failure) {
        Metrics.counter("peach.cache.failure", "operation", "load").increment();
        log.warn("Cache unavailable, reason={}", failure.getClass().getSimpleName());
    }

    <T> T load(String name, Object key, Policy policy, Supplier<T> loader) {
        return loads.load(scope(name) + ":" + id(key), () -> loadOnce(name, key, policy, loader));
    }

    @SuppressWarnings("unchecked")
    private <T> T loadOnce(String name, Object key, Policy policy, Supplier<T> loader) {
        String scope = scope(name);
        String id = id(key);
        byte[] owner = bytes(UUID.randomUUID().toString());
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(250);
        do {
            ValueWrapper hit = lookup(name, key, policy);
            if (hit != null) {
                return (T) hit.get();
            }
            boolean claimed;
            try {
                claimed = Long.valueOf(1).equals(execute(scope, id, CLAIM, ReturnType.INTEGER, owner));
            } catch (RuntimeException failure) {
                unavailable(failure);
                break;
            }
            if (claimed) {
                T value = null;
                boolean success = false;
                try {
                    value = loader.get();
                    success = true;
                    return value;
                } finally {
                    try {
                        boolean skip = !success || value == null && policy.nullTtl().isZero()
                                || value instanceof java.util.Collection<?> items && items.isEmpty()
                                || value instanceof java.util.Map<?, ?> entries && entries.isEmpty();
                        write(scope, id, value, policy, owner, skip ? "release" : "load");
                    } catch (RuntimeException failure) {
                        unavailable(failure);
                    }
                }
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
        } while (System.nanoTime() < end && !Thread.currentThread().isInterrupted());
        return loader.get();
    }

    ValueWrapper put(String name, Object key, Object value, Policy policy, boolean nx) {
        String scope = scope(name);
        String id = id(key);
        try {
            return write(scope, id, value, policy, new byte[0], nx ? "nx" : "put");
        } finally {
            invalidateLocal(scope, id);
        }
    }

    private ValueWrapper write(String scope, String id, Object value, Policy policy, byte[] owner, String mode) {
        long ttl = value == null ? policy.nullTtl().toMillis()
                : policy.redisTtl().toMillis() + ThreadLocalRandom.current().nextLong(jitter + 1);
        byte[] raw = value == null ? new byte[0] : serializer.serialize(value);
        byte[] data = new byte[raw.length + 1];
        if (value != null) {
            data[0] = 1;
            System.arraycopy(raw, 0, data, 1, raw.length);
        }
        byte[] previous = execute(scope, id, WRITE, ReturnType.VALUE, owner, bytes(mode),
                bytes(Long.toString(ttl)), data, TOPIC, message(scope, id));
        return previous == null ? null : decode(previous);
    }

    private ValueWrapper decode(byte[] data) {
        return new SimpleValueWrapper(data[0] == 0 ? null :
                serializer.deserialize(Arrays.copyOfRange(data, 1, data.length)));
    }

    private byte[] message(String scope, String id) {
        return CacheMessageCodec.serialize(new CacheMessage(scope, id));
    }

    boolean remove(String name, Object key, boolean transactional) {
        String scope = scope(name);
        String id = key == null ? null : id(key);
        if (transactional) {
            if (events == null) {
                throw new IllegalStateException("Transactional cache eviction requires JDBC");
            }
            events.enqueue(application, scope, id, this::delete);
            return false;
        }
        return delete(scope, id);
    }

    void retryPending() {
        if (events != null) {
            events.retry(application, this::delete);
        }
    }

    private boolean delete(String scope, String id) {
        try {
            byte[] notice = message(scope, id);
            if (id != null) {
                Long removed = execute(scope, id, EVICT, ReturnType.INTEGER, TOPIC, notice);
                return removed > 0;
            }
            for (int batch = 0; batch < 64; batch++) {
                Long count = execute(scope, "", CLEAR, ReturnType.INTEGER, TOPIC, notice, bytes(prefix(scope) + "entry:"));
                if (count >= 0) {
                    return batch > 0 || count > 0;
                }
            }
            throw new IllegalStateException("Cache clear requires another batch");
        } finally {
            invalidateLocal(scope, id);
        }
    }
}
