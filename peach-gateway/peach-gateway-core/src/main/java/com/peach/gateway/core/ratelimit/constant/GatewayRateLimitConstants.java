package com.peach.gateway.core.ratelimit.constant;

import com.peach.common.constant.SaTokenConstant;

/**
 * 网关限流常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
public final class GatewayRateLimitConstants {

    /**
     * 网关限流状态的 Redis 键前缀。
     */
    public static final String REDIS_KEY_PREFIX = "peach:gateway:rate-limit:v2:";

    /**
     * 从令牌会话读取机构标识的键。
     */
    public static final String TOKEN_SESSION_ORG_ID = SaTokenConstant.TOKEN_SESSION_ORG_ID;

    /**
     * 返回限流配额的响应头。
     */
    public static final String RATE_LIMIT_LIMIT_HEADER = "RateLimit-Limit";

    /**
     * 返回当前剩余额度的响应头。
     */
    public static final String RATE_LIMIT_REMAINING_HEADER = "RateLimit-Remaining";

    /**
     * 返回配额重置时间的响应头。
     */
    public static final String RATE_LIMIT_RESET_HEADER = "RateLimit-Reset";

    /**
     * 通知客户端何时重试的响应头。
     */
    public static final String RETRY_AFTER_HEADER = "Retry-After";

    private GatewayRateLimitConstants() {
        throw new IllegalStateException("Utility class");
    }
}
