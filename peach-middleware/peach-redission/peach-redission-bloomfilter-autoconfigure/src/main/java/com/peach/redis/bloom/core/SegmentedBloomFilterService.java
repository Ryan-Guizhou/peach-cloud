package com.peach.redis.bloom.core;


import com.peach.redis.bloom.autoconfigure.BloomFilterProperties;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RList;
import org.redisson.api.RLock;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
/**
 * Segmented布隆过滤器服务类。
 * - 写入统一进入“尾段”，达到负载阈值时新增下一段；
 * - 读取跨所有段，优先尾段（新→旧），提高命中率与性能；
 * - 并发扩容与初始化通过命名空间级分布式锁保护；
 * - 本地缓存（可选）减少远程调用；
 * - 容量元数据存储于 Redis Map，确保负载计算使用真实容量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public class SegmentedBloomFilterService implements BloomFilterService {

    private final RedissonClient redisson;
    private final BloomFilterProperties props;
    private final CodecProvider codecProvider;
    private final KeyNamingStrategy keyNaming;
    private final BloomScalePolicy scalePolicy;

    // Local caches to reduce Redis round-trips
    private final Map<String, RBloomFilter<Object>> bfCache;

    /**
     * 绑定分段存储、命名及扩容策略。
     *
     * @param redisson Redisson实例
     * @param props 配置属性
     * @param codecProvider 编解码器提供者
     * @param keyNaming 键命名策略
     * @param scalePolicy 扩容策略
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    public SegmentedBloomFilterService(RedissonClient redisson,
                                       BloomFilterProperties props,
                                       CodecProvider codecProvider,
                                       KeyNamingStrategy keyNaming,
                                       BloomScalePolicy scalePolicy) {
        this.redisson = redisson;
        this.props = props;
        this.codecProvider = codecProvider;
        this.keyNaming = keyNaming;
        this.scalePolicy = scalePolicy;
        int cacheLimit = props.getLocalCacheMaximumSize();
        if (cacheLimit <= 0) {
            throw new IllegalArgumentException("Bloom localCacheMaximumSize must be positive");
        }
        this.bfCache = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, RBloomFilter<Object>> eldest) {
                return size() > cacheLimit;
            }
        });
    }

    @Override
    public boolean add(String namespace, Object value) {
        String ns = resolveNamespace(namespace);
        RBloomFilter<Object> tail = getOrCreateTail(ns);
        boolean added = tail.add(value);
        if (added) {
            afterAdd(ns, tail.getName());
        }
        return added;
    }

    @Override
    public boolean mightContain(String namespace, Object value) {
        String ns = resolveNamespace(namespace);
        List<RBloomFilter<Object>> segments = allSegments(ns);
        for (RBloomFilter<Object> bf : segments) {
            if (bf.contains(value)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void addAll(String namespace, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        String ns = resolveNamespace(namespace);
        RBloomFilter<Object> tail = getOrCreateTail(ns);
        long addedCount = 0L;
        for (Object value : values) {
            if (tail.add(value)) {
                addedCount++;
            }
        }
        incrementCount(ns, tail.getName(), addedCount);
        ensureScaleIfNeeded(ns);
    }

    @Override
    public boolean mightContainAll(String namespace, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return true;
        }
        String ns = resolveNamespace(namespace);
        List<RBloomFilter<Object>> segments = allSegments(ns);
        for (Object v : values) {
            boolean found = false;
            for (RBloomFilter<Object> bf : segments) {
                if (bf.contains(v)) {
                    found = true; break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void clear(String namespace) {
        String ns = resolveNamespace(namespace);
        String segmentsKey = keyNaming.segmentsKey(props.getKeyPrefix(), ns);
        RLock lock = redisson.getLock(keyNaming.lockKey(props.getKeyPrefix(), ns));
        lock.lock();
        try {
            RList<String> segs = redisson.getList(segmentsKey);
            for (String segName : segs) {
                RBloomFilter<Object> bf = getBloomFilterCached(segName);
                bf.delete();
                counterFor(ns, segName).delete();
            }
            segs.delete();
            // delete metadata maps
            redisson.getMap(keyNaming.capacityMapKey(props.getKeyPrefix(), ns)).delete();
            redisson.getMap(keyNaming.fppMapKey(props.getKeyPrefix(), ns)).delete();
            // invalidate local caches
            // remove filter handles for this namespace
            synchronized (bfCache) {
                bfCache.keySet().removeIf(name -> name.startsWith(props.getKeyPrefix() + ":" + ns + ":"));
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int segments(String namespace) {
        String ns = resolveNamespace(namespace);
        RList<String> segs = redisson.getList(keyNaming.segmentsKey(props.getKeyPrefix(), ns));
        return segs.size();
    }

    private String resolveNamespace(String ns) {
        return (ns == null || ns.isBlank()) ? props.getDefaultNamespace() : ns;
    }

    /**
     * 获取或创建尾段（必要时进行初始段创建）。
     * 使用命名空间锁避免并发下多次创建同一首段。
     */
    private RBloomFilter<Object> getOrCreateTail(String ns) {
        String segmentsKey = keyNaming.segmentsKey(props.getKeyPrefix(), ns);
        RList<String> segs = redisson.getList(segmentsKey);
        if (segs.isEmpty()) {
            RLock lock = redisson.getLock(keyNaming.lockKey(props.getKeyPrefix(), ns));
            lock.lock();
            try {
                if (segs.isEmpty()) {
                    String segName = keyNaming.segmentName(props.getKeyPrefix(), ns, 0);
                    RBloomFilter<Object> bf = getBloomFilterCached(segName);
                    boolean initialized = bf.tryInit(props.getInitialCapacity(), props.getFalsePositiveProbability());
                    segs.add(segName);
                    counterFor(ns, segName).set(initialized ? 0L : bf.count());
                    // record capacity & fpp metadata
                    redisson.getMap(keyNaming.capacityMapKey(props.getKeyPrefix(), ns)).put(segName, props.getInitialCapacity());
                    redisson.getMap(keyNaming.fppMapKey(props.getKeyPrefix(), ns)).put(segName, props.getFalsePositiveProbability());
                    return bf;
                }
            } finally {
                lock.unlock();
            }
        }
        return getBloomFilterCached(segs.get(segs.size() - 1));
    }

    /**
     * 每次从 Redis 读取段目录。历史的无失效本地列表快照会使其他实例新增段不可见，
     * 从而让已写入的值被错误判定为不存在；句柄本身仍可按配置缓存。
     */
    private List<RBloomFilter<Object>> allSegments(String ns) {
        RList<String> segments = redisson.getList(keyNaming.segmentsKey(props.getKeyPrefix(), ns));
        List<String> names = new ArrayList<>(segments.readAll());
        Collections.reverse(names);
        return names.stream().map(this::getBloomFilterCached).toList();
    }

    private void afterAdd(String ns, String segmentName) {
        incrementCount(ns, segmentName, 1L);
        ensureScaleIfNeeded(ns);
    }

    /**
     * 累计过滤器分段的写入计数。
     *
     * @param ns 命名空间
     * @param segmentName 分段名称
     * @param delta 变更量
     */
    private void incrementCount(String ns, String segmentName, long delta) {
        if (delta <= 0L) {
            return;
        }
        getCount(ns, segmentName).addAndGet(delta);
    }

    private RAtomicLong counterFor(String ns, String segmentName) {
        return redisson.getAtomicLong(keyNaming.segmentCountKey(props.getKeyPrefix(), ns, segmentName));
    }

    /**
     * 旧版默认策略用的是 {prefix}:{namespace}:count（全部分段共享）。
     * 新版各段独立计数；首次发现旧段缺少新计数键时，在命名空间锁下
     * 从 BloomFilter 位图估算当前数量并初始化，保留旧 key 以便回滚。
     */
    private RAtomicLong getCount(String ns, String segmentName) {
        RAtomicLong counter = counterFor(ns, segmentName);
        if (!counter.isExists()) {
            RLock lock = redisson.getLock(keyNaming.lockKey(props.getKeyPrefix(), ns));
            lock.lock();
            try {
                if (!counter.isExists()) {
                    counter.set(Math.max(0L, getBloomFilterCached(segmentName).count()));
                }
            } finally {
                lock.unlock();
            }
        }
        return counter;
    }

    /**
     * 当尾段负载达到阈值时触发扩容：
     * - 在锁保护下二次检查，避免并发重复扩容；
     * - 新增下一段，并初始化计数与容量元数据；
     * - 刷新本地缓存段名快照。
     */
    private void ensureScaleIfNeeded(String ns) {
        String segmentsKey = keyNaming.segmentsKey(props.getKeyPrefix(), ns);
        RList<String> segs = redisson.getList(segmentsKey);
        if (segs.isEmpty()) {
            return;
        }
        String tailName = segs.get(segs.size() - 1);
        // read real capacity from capacity map
        RMap<String, Long> capMap = redisson.getMap(keyNaming.capacityMapKey(props.getKeyPrefix(), ns));
        Long capacity = capMap.get(tailName);
        if (capacity == null || capacity <= 0) {
            capacity = (long) Math.ceil(props.getInitialCapacity() * Math.pow(props.getScaleFactor(), Math.max(0, segs.size() - 1)));
            capMap.put(tailName, capacity);
        }
        long count = getCount(ns, tailName).get();

        double load = (capacity == 0) ? 1.0 : (double) count / (double) capacity;
        if (load >= props.getLoadFactor() && segs.size() < props.getMaxSegments()) {
            RLock lock = redisson.getLock(keyNaming.lockKey(props.getKeyPrefix(), ns));
            lock.lock();
            try {
                // re-read to avoid race
                segs = redisson.getList(segmentsKey);
                String currentTail = segs.get(segs.size() - 1);
                // 加锁前已有其他实例完成扩容。
                if (!Objects.equals(currentTail, tailName)) {
                    return;
                }

                long nextCapacity = scalePolicy.nextCapacity(capacity, props.getScaleFactor());
                String nextName = keyNaming.segmentName(props.getKeyPrefix(), ns, segs.size());
                RBloomFilter<Object> next = getBloomFilterCached(nextName);
                boolean initialized = next.tryInit(nextCapacity, props.getFalsePositiveProbability());
                segs.add(nextName);
                counterFor(ns, nextName).set(initialized ? 0L : next.count());
                // write capacity & fpp metadata
                redisson.getMap(keyNaming.capacityMapKey(props.getKeyPrefix(), ns)).put(nextName, nextCapacity);
                redisson.getMap(keyNaming.fppMapKey(props.getKeyPrefix(), ns)).put(nextName, props.getFalsePositiveProbability());
            } finally {
                lock.unlock();
            }
        }
    }

    /**
     * 获取 BloomFilter 句柄；启用本地缓存时将句柄缓存于进程内，降低重复构造成本。
     */
    private RBloomFilter<Object> getBloomFilterCached(String name) {
        if (!props.isEnableLocalCache()) {
            return redisson.getBloomFilter(name, codecProvider.codec());
        }
        return bfCache.computeIfAbsent(name, n -> redisson.getBloomFilter(n, codecProvider.codec()));
    }

    @Override
    public void initNamespace(String namespace, Long initialCapacityOverride, Double falsePositiveProbabilityOverride) {
        String ns = resolveNamespace(namespace);
        String segmentsKey = keyNaming.segmentsKey(props.getKeyPrefix(), ns);
        RList<String> segs = redisson.getList(segmentsKey);
        if (segs.isEmpty()) {
            RLock lock = redisson.getLock(keyNaming.lockKey(props.getKeyPrefix(), ns));
            lock.lock();
            try {
                if (segs.isEmpty()) {
                    String segName = keyNaming.segmentName(props.getKeyPrefix(), ns, 0);
                    RBloomFilter<Object> bf = getBloomFilterCached(segName);
                    long cap = initialCapacityOverride != null && initialCapacityOverride > 0 ? initialCapacityOverride : props.getInitialCapacity();
                    double fpp = falsePositiveProbabilityOverride != null && falsePositiveProbabilityOverride > 0 ? falsePositiveProbabilityOverride : props.getFalsePositiveProbability();
                    boolean initialized = bf.tryInit(cap, fpp);
                    segs.add(segName);
                    counterFor(ns, segName).set(initialized ? 0L : bf.count());
                    // record capacity metadata
                    redisson.getMap(keyNaming.capacityMapKey(props.getKeyPrefix(), ns)).put(segName, cap);
                    // record fpp metadata
                    redisson.getMap(keyNaming.fppMapKey(props.getKeyPrefix(), ns)).put(segName, fpp);
                }
            } finally {
                lock.unlock();
            }
        }
    }

    @Override
    public BloomStatus status(String namespace) {
        String ns = resolveNamespace(namespace);
        String segmentsKey = keyNaming.segmentsKey(props.getKeyPrefix(), ns);
        RList<String> segs = redisson.getList(segmentsKey);
        List<String> names = new ArrayList<>(segs.readAll());
        BloomStatus out = new BloomStatus();
        out.namespace = ns;
        out.segments = names.size();
        out.tailSegment = names.isEmpty() ? null : names.get(names.size() - 1);
        List<BloomStatus.SegmentStatus> sList = new ArrayList<>();
        RMap<String, Long> capMap = redisson.getMap(keyNaming.capacityMapKey(props.getKeyPrefix(), ns));
        RMap<String, Double> fppMap = redisson.getMap(keyNaming.fppMapKey(props.getKeyPrefix(), ns));

        long totalCap = 0L;
        long totalCnt = 0L;
        double productOneMinusFpp = 1.0d;

        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            long cap = Optional.ofNullable(capMap.get(name)).orElse(0L);
            long cnt = getCount(ns, name).get();
            double fpp = Optional.ofNullable(fppMap.get(name)).orElse(props.getFalsePositiveProbability());
            BloomStatus.SegmentStatus ss = new BloomStatus.SegmentStatus();
            ss.name = name;
            ss.index = i;
            ss.capacity = cap;
            ss.countApprox = cnt;
            ss.load = cap == 0 ? 0.0d : (double) cnt / (double) cap;
            ss.fpp = fpp;
            sList.add(ss);
            totalCap += cap;
            totalCnt += cnt;
            productOneMinusFpp *= (1.0d - Math.clamp(fpp, 0.0d, 1.0d));
        }

        out.segmentStatuses = sList;
        out.totalCapacity = totalCap;
        out.totalCountApprox = totalCnt;
        out.effectiveFpp = 1.0d - productOneMinusFpp;
        return out;
    }
}
