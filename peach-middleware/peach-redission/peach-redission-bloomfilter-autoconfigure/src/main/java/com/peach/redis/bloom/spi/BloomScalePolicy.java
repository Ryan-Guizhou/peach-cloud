package com.peach.redis.bloom.spi;

/**
 * 布隆缩放策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public interface BloomScalePolicy {
    /**
     * 返回当前尾段的容量，用于估算负载；默认使用初始容量按段指数增长
     *
     * @param segmentName 分段名称
     * @param initialCapacity 初始容量
     * @param segmentIndex 分段序号
     * @return 指定分段容量
     */
    long capacityOf(String segmentName, long initialCapacity, int segmentIndex);

    /**
     * 计算下一段容量
     *
     * @param currentCapacity 当前容量
     * @param scaleFactor 扩容倍数
     * @return 下一分段容量
     */
    long nextCapacity(long currentCapacity, double scaleFactor);

    /**
     * 取得分段扩容策略的注册名称。
     *
     * @return 策略注册名
     */
    String getName();

    /**
     * 选择布隆过滤器默认扩容策略。
     *
     * @return 默认扩容策略
     */
    static BloomScalePolicy defaultPolicy() {
        return new DefaultBloomScalePolicy();
    }

    /**
     * 默认布隆ScalePolicy。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    final class DefaultBloomScalePolicy implements BloomScalePolicy {

        @Override
        public long capacityOf(String segmentName, long initialCapacity, int segmentIndex) {
            double cap = initialCapacity * Math.pow(2.0, Math.max(0, segmentIndex));
            return (long) Math.max(initialCapacity, cap);
        }

        @Override
        public long nextCapacity(long currentCapacity, double scaleFactor) {
            double next = currentCapacity * Math.max(1.1d, scaleFactor);
            return (long) Math.ceil(next);
        }

        @Override
        public String getName() {
            return DefaultBloomScalePolicy.class.getSimpleName();
        }
    }
}
