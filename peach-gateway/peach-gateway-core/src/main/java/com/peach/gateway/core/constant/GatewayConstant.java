package com.peach.gateway.core.constant;

import com.peach.common.constant.ServicePathConstant;
import com.peach.common.constant.AuthApiConstant;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.SaTokenConstant;

/**
 * 网关常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/11 14:45
 */
public final class GatewayConstant {

    private GatewayConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 包含登录 ID 的 token 签名原文模板。
     *
     * @deprecated 请使用 {@link SaTokenConstant#TOKEN_INCLUDE_USER}
     */
    @Deprecated
    public static final String TOKEN_INCLUDE_USER = SaTokenConstant.TOKEN_INCLUDE_USER;

    /**
     * 登录 ID 格式化失败时使用的 token 签名原文模板。
     *
     * @deprecated 请使用 {@link SaTokenConstant#TOKEN_NOT_INCLUDE_USER}
     */
    @Deprecated
    public static final String TOKEN_NOT_INCLUDE_USER = SaTokenConstant.TOKEN_NOT_INCLUDE_USER;

    /**
     * 网关可信请求 ID 请求头。
     */
    public static final String REQUEST_ID_HEADER = PubCommonConst.HEADER_REQUEST_ID;

    /**
     * 动态客户端地址黑名单 Redis Set key。
     */
    public static final String RISK_CONTROL_BLOCKED_IP_KEY = "peach:gateway:risk-control:blocked-ip:";

    /**
     * 动态客户端地址白名单 Redis Set key。
     */
    public static final String RISK_CONTROL_WHITELIST_IP_KEY = "peach:gateway:risk-control:whitelist-ip";

    /**
     * 用户 API 资源授权 Redis Set key 前缀。
     */
    public static final String USER_API_RESOURCE_CACHE_PREFIX = SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX;


    /** 请求标识和安全过滤器按此顺序执行。 */
    public static final int REQUEST_ORDER = -300;
    public static final int WEBSOCKET_ORDER = -295;
    public static final int IP_WHITELIST_ORDER = -290;
    public static final int RISK_CONTROL_ORDER = -250;
    public static final int AUTHORIZATION_ORDER = -200;
    public static final int RATE_LIMIT_ORDER = -175;

    public static final String SWITCH_CONTEXT_PATH =
            ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.SWITCH_CONTEXT;
    public static final int MAX_WEBSOCKET_TOKEN_LENGTH = 4096;
    public static final String PERMISSION_DENIED = "Permission denied";
    public static final String SESSION_REPLACED_MESSAGE = "Session replaced";
    public static final String AUTHENTICATION_REQUIRED = "Authentication required";
    public static final String ROLE_DENIED = "Role permission denied";
    public static final String SECONDARY_AUTH_REQUIRED = "Secondary authentication required";
    public static final String ACCOUNT_RESTRICTED = "Account access restricted";
    public static final String AUTH_UNAVAILABLE = "Authentication service unavailable";
    public static final String AUTH_ERROR = "Authentication service error";
    public static final String SESSION_STATE_HEADER = "X-Peach-Session-State";
    public static final String SESSION_REPLACED = "replaced";
    public static final String RISK_BLOCKED = "Request blocked by gateway security policy";
    public static final String UNKNOWN_CLIENT = "unknown";

    public static final String REDIS_BLOCKED_IP = "redis-blocked-ip";
    public static final String URI_LENGTH = "uri-length";
    public static final String HEADER_COUNT = "header-count";
    public static final String UNSUPPORTED_METHOD = "unsupported-method";
    public static final String BLOCKED_IP = "blocked-ip";
    public static final String BLOCKED_USER_AGENT = "blocked-user-agent";
    public static final String RATE_LIMIT_BLOCKED = "Request blocked by gateway rate limit policy";
    public static final String TOO_MANY_REQUESTS = "Too many requests";
    public static final String RATE_LIMIT_UNAVAILABLE = "Rate limit service unavailable";
    public static final String FAIL_OPEN = "fail-open";
    public static final String FAIL_CLOSED = "fail-closed";
}
