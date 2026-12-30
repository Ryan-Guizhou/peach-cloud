package com.peach.redis.bloom.core;

import com.peach.redis.bloom.autoconfigure.BloomFilterProperties;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import org.redisson.api.RedissonClient;

/**
 * 逻辑句柄不保留 Redis 位图参数，其他节点重建后可立即使用新结构。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
public final class BloomFilterManager {
    private final RedissonClient client;
    private final BloomFilterProperties defaults;
    private final CodecProvider codec;
    private final KeyNamingStrategy naming;
    private final BloomScalePolicy scale;
    private final String prefix;

    public BloomFilterManager(RedissonClient client, BloomFilterProperties defaults, CodecProvider codec,
                              KeyNamingStrategy naming, BloomScalePolicy scale, String application) {
        this.client = client;
        this.defaults = defaults;
        this.codec = codec;
        this.naming = naming;
        this.scale = scale;
        this.prefix = "peach:bloom:" + application;
    }

    public <T> BloomFilter<T> getFilter(String name) {
        if (name == null || !name.matches("[a-zA-Z0-9_.:-]{1,256}")) {
            throw new IllegalArgumentException("Invalid Bloom name");
        }
        return new BloomFilter<>(client, defaults, codec, naming, scale, prefix, name);
    }

    public <T> BloomFilter<T> getOrCreate(String name, BloomFilterOptions options) {
        BloomFilter<T> filter = getFilter(name);
        filter.initialize(options);
        return filter;
    }
}
