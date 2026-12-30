package com.peach.redis.bloom.core;

import com.peach.redis.bloom.autoconfigure.BloomFilterProperties;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 同一名称的重建、增量与清理共用锁。重建期间读请求直接回源，加载器负责确认存量与增量均已覆盖。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
public final class BloomFilter<T> {
    private static final Logger LOG = LoggerFactory.getLogger(BloomFilter.class);
    private final RedissonClient client;
    private final BloomFilterProperties defaults;
    private final SegmentedBloom segments;
    private final String directory;
    private final String lockName;
    private final String name;
    private final String codecName;

    BloomFilter(RedissonClient client, BloomFilterProperties defaults, CodecProvider codec, KeyNamingStrategy naming,
                BloomScalePolicy scale, String prefix, String name) {
        this.client = client;
        this.defaults = defaults;
        this.name = name;
        this.codecName = codec.getName();
        this.directory = naming.segmentsKey(prefix, name);
        this.lockName = naming.lockKey(prefix, name);
        this.segments = new SegmentedBloom(client, defaults, codec, naming, scale, prefix);
    }

    private RBucket<String> state() {
        return client.getBucket(directory + ":state", StringCodec.INSTANCE);
    }

    private <R> R exclusive(Supplier<R> operation) {
        RLock lock = client.getLock(lockName);
        if (!lock.tryLock()) {
            throw new IllegalStateException("Bloom operation in progress");
        }
        try {
            return operation.get();
        } finally {
            lock.unlock();
        }
    }

    void initialize(BloomFilterOptions options) {
        exclusive(() -> {
            BloomStatus status = segments.status(name);
            if (status.segments == 0) {
                state().set("INCOMPLETE");
                segments.initNamespace(name, options.initialCapacity(), options.falsePositiveProbability());
            } else {
                var first = status.segmentStatuses.getFirst();
                if (first.capacity != options.initialCapacity() || first.fpp != options.falsePositiveProbability()) {
                    throw new IllegalStateException("Rebuild required to change Bloom options");
                }
            }
            return null;
        });
    }

    private RBucket<String> gap() {
        return client.getBucket(directory + ":unsynced", StringCodec.INSTANCE);
    }

    public boolean add(T value) {
        return append(java.util.Collections.singletonList(value));
    }

    public void addAll(Collection<? extends T> values) {
        append(values);
    }

    private boolean append(Collection<? extends T> values) {
        try {
            return exclusive(() -> {
                if (!defaults.isEnabled()) {
                    throw new IllegalStateException("Bloom disabled");
                }
                boolean restore = ready(state().get()) && segments.intact(name);
                state().set("INCOMPLETE");
                boolean changed = false;
                for (T value : values) {
                    changed |= segments.add(name, Objects.requireNonNull(value));
                }
                if (restore) {
                    complete();
                }
                return changed;
            });
        } catch (RuntimeException failure) {
            // 锁竞争也可能意味着业务写入已经提交，独立标记不能被正在运行的重建覆盖。
            try {
                gap().set("1");
            } catch (RuntimeException unavailable) {
                failure.addSuppressed(unavailable);
            }
            throw failure;
        }
    }

    public BloomResult check(T value) {
        if (!defaults.isEnabled() || value == null) {
            return BloomResult.UNKNOWN;
        }
        try {
            return exclusive(() -> {
                String state = state().get();
                if (state == null || !state.startsWith("READY:") && !"INCOMPLETE".equals(state)) {
                    return BloomResult.UNKNOWN;
                }
                if (segments.mightContain(name, value)) {
                    return BloomResult.MIGHT_EXIST;
                }
                return ready(state) && segments.intact(name)
                        ? BloomResult.DEFINITELY_NOT_EXIST : BloomResult.UNKNOWN;
            });
        } catch (RuntimeException failure) {
            LOG.debug("Bloom check bypassed, reason={}", failure.getClass().getSimpleName());
            return BloomResult.UNKNOWN;
        }
    }

    private boolean ready(String state) {
        return state != null && state.startsWith("READY:") && state.equals("READY:" + codecName + ":" + segments.segments(name))
                && segments.segments(name) > 0 && !gap().isExists();
    }

    private void complete() {
        if (!client.getLock(lockName).isHeldByCurrentThread() || gap().isExists() || !segments.intact(name)) {
            throw new IllegalStateException("Incomplete Bloom data or lost ownership");
        }
        state().set("READY:" + codecName + ":" + segments.segments(name));
    }

    /** 调用方在写入无法同步、同步中断或发现数据缺口时先撤销否定判断。 */
    public void suspend() {
        exclusive(() -> {
            state().set("DISABLED");
            return null;
        });
    }

    /** 同步分页回调，只有完整读取并追平增量后才允许正常返回。失败后只能重新构建。 */
    public void rebuild(BloomFilterOptions options, Consumer<Consumer<T>> loadAll) {
        exclusive(() -> {
            if (!defaults.isEnabled()) {
                throw new IllegalStateException("Bloom disabled");
            }
            state().set("BUILDING");
            gap().delete();
            try {
                segments.clear(name);
                segments.initNamespace(name, options.initialCapacity(), options.falsePositiveProbability());
                loadAll.accept(value -> {
                    if (!client.getLock(lockName).isHeldByCurrentThread()) {
                        throw new IllegalStateException("Lost Bloom rebuild ownership");
                    }
                    segments.add(name, Objects.requireNonNull(value));
                });
                complete();
            } catch (RuntimeException failure) {
                if (client.getLock(lockName).isHeldByCurrentThread()) {
                    state().set("FAILED");
                }
                throw failure;
            }
            return null;
        });
    }

    public void clear() {
        exclusive(() -> {
            state().delete();
            segments.clear(name);
            gap().delete();
            return null;
        });
    }

    public BloomStatus status() {
        return exclusive(() -> {
            BloomStatus status = segments.status(name);
            String state = state().get();
            status.state = !defaults.isEnabled() ? "DISABLED" : state == null ? "UNINITIALIZED"
                    : ready(state) && segments.intact(name) ? "READY" : state.startsWith("READY:") ? "INCOMPLETE" : state;
            return status;
        });
    }
}
