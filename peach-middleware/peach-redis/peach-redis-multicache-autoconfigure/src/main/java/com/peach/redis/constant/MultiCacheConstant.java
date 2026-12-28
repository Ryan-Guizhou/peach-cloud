package com.peach.redis.constant;

/**
 * 多语言缓存常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/19 17:51
 */
public final class MultiCacheConstant {

    private MultiCacheConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 节点间通知缓存变更的主题。
     */
    public static final String CACHE_MESSAGE_TOPIC = "cache-message-topic";

    /**
     * 拼接 Redis 缓存键的分隔符。
     */
    public static final String REDIS_KEY_SEPARATOR = ":";

}
