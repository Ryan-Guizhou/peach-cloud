package com.peach.redis.bloom.core;

/**
 * 首段容量和全部分段沿用的目标误判率。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
public record BloomFilterOptions(long initialCapacity, double falsePositiveProbability) {
    public BloomFilterOptions {
        if (initialCapacity < 1 || !(falsePositiveProbability > 0 && falsePositiveProbability < 1)) {
            throw new IllegalArgumentException("Invalid Bloom filter options");
        }
    }
}
