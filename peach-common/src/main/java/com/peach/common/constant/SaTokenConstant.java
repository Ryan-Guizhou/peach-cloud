package com.peach.common.constant;

/**
 * 登录令牌的组成格式，以及会话中租户和机构上下文的键。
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

    /** 当前 Token Session 中保存的租户 ID。 */
    public static final String TOKEN_SESSION_TENANT_ID = "peach:context:tenantId";

    /** 当前 Token Session 中保存的机构 ID。 */
    public static final String TOKEN_SESSION_ORG_ID = "peach:context:orgId";

    /** 当前 Token Session 的上下文版本。 */
    public static final String TOKEN_SESSION_CONTEXT_VERSION = "peach:context:version";

    /** 用户 API 资源授权 Redis Set key 前缀。 */
    public static final String USER_API_RESOURCE_CACHE_PREFIX = "peach:security:user:api-resources:";

    /** 按用户、租户及机构隔离的上下文缓存 Key 前缀。 */
    public static final String USER_CONTEXT_CACHE_PREFIX = "peach:security:user:context:";

    /**
     * 生成当前作用域的上下文缓存键。
     * @param userId 用户业务 ID
     * @param tenantId 租户业务 ID
     * @param orgId 机构业务 ID
     * @return 当前作用域缓存键
     */
    public static String userContextCacheKey(String userId, String tenantId, String orgId) {
        return USER_CONTEXT_CACHE_PREFIX + userId + ":" + tenantId + ":" + orgId;
    }

    /**
     * 生成当前作用域的 API 权限缓存键。
     * @param userId 用户业务 ID
     * @param tenantId 租户业务 ID
     * @param orgId 机构业务 ID
     * @return 当前作用域的 API 权限缓存键
     */
    public static String userApiResourceCacheKey(String userId, String tenantId, String orgId) {
        return USER_API_RESOURCE_CACHE_PREFIX + userId + ":" + tenantId + ":" + orgId;
    }
}
