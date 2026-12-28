package com.peach.redis.stream.constant;

/**
 * Redis流常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/18 16:12
 */
public final class RedisStreamContant {

    private RedisStreamContant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 按消费组分发的模式标识。
     */
    public static final String GROUP = "group";

    /**
     * 向各订阅方广播的模式标识。
     */
    public static final String BROADCAST = "broadcast";

    /**
     * 构造消息流名称的公共前缀。
     */
    public static final String REDIS_STREAM_PREFIX = "peach.redis.stream";

}
