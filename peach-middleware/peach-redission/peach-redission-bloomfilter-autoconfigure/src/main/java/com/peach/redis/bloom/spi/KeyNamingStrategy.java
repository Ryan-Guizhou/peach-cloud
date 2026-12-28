package com.peach.redis.bloom.spi;



import com.peach.redis.bloom.constant.KeyConstant;

import java.text.MessageFormat;

/**
 * 键Naming策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public interface KeyNamingStrategy {
    /**
     * 段列表键：存储命名空间下的所有段名（RList）
     *
     * @param prefix 名称前缀
     * @param namespace 业务命名空间
     * @return 分段集合键
     */
    String segmentsKey(String prefix, String namespace);
    /**
     * 命名空间锁键：保护初始化与扩容的并发（RLock）
     *
     * @param prefix 名称前缀
     * @param namespace 业务命名空间
     * @return 扩容锁键
     */
    String lockKey(String prefix, String namespace);
    /**
     * 单段的 BloomFilter 键名
     *
     * @param prefix 名称前缀
     * @param namespace 业务命名空间
     * @param index 目标索引
     * @return 分段实例名称
     */
    String segmentName(String prefix, String namespace, int index);
    /**
     * 单段计数键：记录近似写入数量（RAtomicLong）
     *
     * @param prefix 名称前缀
     * @param namespace 业务命名空间
     * @param segmentName 分段名称
     * @return 分段计数键
     */
    String segmentCountKey(String prefix, String namespace, String segmentName);
    /**
     * 容量元数据映射键：记录每段实际容量（RMap）
     *
     * @param prefix 名称前缀
     * @param namespace 业务命名空间
     * @return 容量映射键
     */
    String capacityMapKey(String prefix, String namespace);
    /**
     * FPP 元数据映射键：记录每段的误报率（RMap）
     *
     * @param prefix 名称前缀
     * @param namespace 业务命名空间
     * @return 误判率映射键
     */
    String fppMapKey(String prefix, String namespace);

    /**
     * 获取键命名策略的注册名称。
     *
     * @return 命名策略注册名
     */
    String getName();

    /**
     * 选择默认 Redis 键命名规则。
     *
     * @return 默认命名策略
     */
    static KeyNamingStrategy defaultStrategy() {
        return new DefaultKeyNamingStrategy();
    }

    /**
     * 默认KeyNamingStrategy。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    final class DefaultKeyNamingStrategy implements KeyNamingStrategy {

        @Override
        public String segmentsKey(String prefix, String namespace) {
            return MessageFormat.format(KeyConstant.SEGMENT_KEY, prefix, namespace);
        }

        @Override
        public String lockKey(String prefix, String namespace) {
            return MessageFormat.format(KeyConstant.LOCK_KEY, prefix, namespace);
        }

        @Override
        public String segmentName(String prefix, String namespace, int index) {
            return MessageFormat.format(KeyConstant.SEGMENT_NAME_KEY, prefix, namespace, index);
        }

        @Override
        public String segmentCountKey(String prefix, String namespace, String segmentName) {
            return MessageFormat.format(KeyConstant.SEGMENT_COUNT_KEY, prefix, namespace, segmentName);
        }

        @Override
        public String capacityMapKey(String prefix, String namespace) {
            return MessageFormat.format(KeyConstant.CAPACITY_MAP_KEY, prefix, namespace);
        }

        @Override
        public String fppMapKey(String prefix, String namespace) {
            return MessageFormat.format(KeyConstant.FPP_MAP_KEY, prefix, namespace);
        }

        @Override
        public String getName() {
            return DefaultKeyNamingStrategy.class.getSimpleName();
        }
    }
}
