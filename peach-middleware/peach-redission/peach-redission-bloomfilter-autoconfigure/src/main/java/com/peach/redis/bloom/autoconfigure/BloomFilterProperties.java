package com.peach.redis.bloom.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 布隆过滤器配置属性。
 * 支持：
 * - 键前缀与默认命名空间控制；
 * - 初始容量与误判率（FPP）；
 * - 负载阈值与扩容倍率；
 * - 段数上限与本地缓存开关。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@ConfigurationProperties(prefix = "peach.redis.bloom")
public class BloomFilterProperties {

    /**
     * Redis key 前缀，便于多应用隔离
     */
    private String keyPrefix = "bloom";

    /**
     * 初始容量（预估插入量）
     */
    private long initialCapacity = 1_000_000L;

    /**
     * 误判率（FPP）
     */
    private double falsePositiveProbability = 0.001d;

    /**
     * 当尾段负载达到该比例时扩容（0~1），建议 0.85~0.95
     */
    private double loadFactor = 0.9d;

    /**
     * 容量扩展倍数（例如 2.0 表示每次新段容量翻倍）
     */
    private double scaleFactor = 2.0d;

    /**
     * 单命名空间最大段数，防止段数量无限增长
     */
    private int maxSegments = 32;

    /**
     * 默认命名空间，如果未显式传递可使用该值
     */
    private String defaultNamespace = "default";

    /**
     * 是否启用 BloomFilter 句柄本地缓存；段目录始终从 Redis 读取，保障跨实例扩容可见性
     */
    private boolean enableLocalCache = true;

    /**
     * 本地句柄缓存的最大条目数；只限制 JVM 缓存，不限制 Redis 分段数量。
     */
    private int localCacheMaximumSize = 4096;

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public long getInitialCapacity() {
        return initialCapacity;
    }

    public void setInitialCapacity(long initialCapacity) {
        this.initialCapacity = initialCapacity;
    }

    public double getFalsePositiveProbability() {
        return falsePositiveProbability;
    }

    public void setFalsePositiveProbability(double falsePositiveProbability) {
        this.falsePositiveProbability = falsePositiveProbability;
    }

    public double getLoadFactor() {
        return loadFactor;
    }

    public void setLoadFactor(double loadFactor) {
        this.loadFactor = loadFactor;
    }

    public double getScaleFactor() {
        return scaleFactor;
    }

    public void setScaleFactor(double scaleFactor) {
        this.scaleFactor = scaleFactor;
    }

    public int getMaxSegments() {
        return maxSegments;
    }

    public void setMaxSegments(int maxSegments) {
        this.maxSegments = maxSegments;
    }

    public String getDefaultNamespace() {
        return defaultNamespace;
    }

    public void setDefaultNamespace(String defaultNamespace) {
        this.defaultNamespace = defaultNamespace;
    }

    public boolean isEnableLocalCache() {
        return enableLocalCache;
    }

    public void setEnableLocalCache(boolean enableLocalCache) {
        this.enableLocalCache = enableLocalCache;
    }

    public int getLocalCacheMaximumSize() {
        return localCacheMaximumSize;
    }

    /**
     * 设置本地过滤器句柄缓存容量。
     *
     * @param localCacheMaximumSize 本地缓存容量上限
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    public void setLocalCacheMaximumSize(int localCacheMaximumSize) {
        if (localCacheMaximumSize <= 0) {
            throw new IllegalArgumentException("Bloom localCacheMaximumSize must be positive");
        }
        this.localCacheMaximumSize = localCacheMaximumSize;
    }
}
