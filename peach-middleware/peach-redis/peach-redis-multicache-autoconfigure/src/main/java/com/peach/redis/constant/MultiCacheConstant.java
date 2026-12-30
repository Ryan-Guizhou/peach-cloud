package com.peach.redis.constant;

/**
 * 多级缓存常量。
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
}
