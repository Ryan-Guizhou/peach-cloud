package com.peach.redis.bloom.constant;

/**
 * 键常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/11/27 15:17
 */
public final class KeyConstant {

    private KeyConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 布隆过滤器分段的键标识。
     */
    public static final String SEGMENT_KEY = "{0}:{1}:segments";

    /**
     * 串行化分段变更的锁键。
     */
    public static final String LOCK_KEY = "{0}:{1}:lock";

    /**
     * 保存分段名称的键。
     */
    public static final String SEGMENT_NAME_KEY = "{0}:{1}:segment{2}";

    /**
     * 保存现有分段数量的键。
     */
    public static final String SEGMENT_COUNT_KEY = "{0}:{1}:count:{2}";

    /**
     * 记录分段容量的映射键。
     */
    public static final String CAPACITY_MAP_KEY = "{0}:{1}:capacity";

    /**
     * 记录分段误判率的映射键。
     */
    public static final String FPP_MAP_KEY = "{0}:{1}:fpp";
}
