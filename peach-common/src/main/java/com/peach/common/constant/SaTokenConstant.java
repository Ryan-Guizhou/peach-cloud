package com.peach.common.constant;

/**
 * 登录令牌的组成格式，以及会话中机构上下文的键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public final class SaTokenConstant {

    private SaTokenConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 包含登录 ID 的 token 签名原文模板。
     */
    public static final String TOKEN_INCLUDE_USER = "{0}-{1}-{2}";

    /**
     * 登录 ID 格式化失败时使用的 token 签名原文模板。
     */
    public static final String TOKEN_NOT_INCLUDE_USER = "{0}-{1}";

    /**
     * 当前 Token Session 中保存的机构 ID。
     */
    public static final String TOKEN_SESSION_ORG_ID = "peach:context:orgId";

    /**
     * 当前 Token Session 的上下文版本。
     */
    public static final String TOKEN_SESSION_CONTEXT_VERSION = "peach:context:version";

    /**
     * 用户 API 资源授权 Redis Set key 前缀。
     */
    public static final String USER_API_RESOURCE_CACHE_PREFIX = "peach:security:user:api-resources:";

    /** 用户按钮权限缓存前缀。 */
    public static final String USER_BUTTON_RESOURCE_CACHE_PREFIX = "peach:security:user:button-resources:";

    public static String userApiResourceCacheKey(String userId, String orgId) {
        return USER_API_RESOURCE_CACHE_PREFIX + userId + ":" + orgId;
    }
}
