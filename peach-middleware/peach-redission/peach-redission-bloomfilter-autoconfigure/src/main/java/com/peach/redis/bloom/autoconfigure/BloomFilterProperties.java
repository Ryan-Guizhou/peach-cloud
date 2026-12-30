package com.peach.redis.bloom.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Nacos 重绑定只影响后续创建、扩容及运行开关。容量和误判率由已创建的过滤器保存。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@ConfigurationProperties(prefix = "peach.redis.bloom")
public class BloomFilterProperties {
    private volatile boolean enabled = true;
    private volatile long initialCapacity = 1_000_000L;
    private volatile double falsePositiveProbability = 0.001d;
    private volatile int maxSegments = 8;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getInitialCapacity() {
        return initialCapacity;
    }

    public void setInitialCapacity(long capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Invalid Bloom capacity");
        }
        initialCapacity = capacity;
    }

    public double getFalsePositiveProbability() {
        return falsePositiveProbability;
    }

    public void setFalsePositiveProbability(double probability) {
        if (!(probability > 0 && probability < 1)) {
            throw new IllegalArgumentException("Invalid Bloom probability");
        }
        falsePositiveProbability = probability;
    }

    public int getMaxSegments() {
        return maxSegments;
    }

    public void setMaxSegments(int limit) {
        if (limit < 1 || limit > 64) {
            throw new IllegalArgumentException("Invalid Bloom segment limit");
        }
        maxSegments = limit;
    }
}
