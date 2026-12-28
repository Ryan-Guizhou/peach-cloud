package com.peach.redission.bloomfilter.quickstart.provider;

import com.peach.redis.bloom.spi.BloomScalePolicy;

/**
 * 固定倍增扩容示例（自定义策略不使用配置中的倍率）；溢出明确失败，替代旧示例对初始容量的隐含假设。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
public class CustomScalePolicy implements BloomScalePolicy {
    @Override
    public long capacityOf(String segmentName, long initialCapacity, int segmentIndex) {
        if (initialCapacity <= 0 || segmentIndex < 0 || segmentIndex > 62) {
            throw new IllegalArgumentException("Bloom segment capacity is invalid");
        }
        return Math.multiplyExact(initialCapacity, 1L << segmentIndex);
    }

    @Override
    public long nextCapacity(long currentCapacity, double scaleFactor) {
        if (currentCapacity <= 0 || !Double.isFinite(scaleFactor) || scaleFactor <= 1) {
            throw new IllegalArgumentException("Bloom capacity and scale factor are invalid");
        }
        return Math.multiplyExact(currentCapacity, 2L);
    }

    @Override
    public String getName() {
        return "quickstart-bounded-scale";
    }
}
