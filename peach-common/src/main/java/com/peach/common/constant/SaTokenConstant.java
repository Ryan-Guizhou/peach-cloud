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

    /** 当前令牌关联的持久账号授权版本。 */
    public static final String TOKEN_SESSION_USER_AUTH_VERSION = "peach:context:userAuthVersion";

    /** 用户全局授权版本读模型；阻断状态与正常版本使用同一键。 */
    public static final String USER_AUTH_VERSION_PREFIX = "peach:security:version:user:";

    /** 用户 API 资源授权 Redis Set key 前缀。 */
    public static final String USER_API_RESOURCE_CACHE_PREFIX = "peach:security:user:api-resources:";

    /** 按用户、租户及机构隔离的上下文缓存 Key 前缀。 */
    public static final String USER_CONTEXT_CACHE_PREFIX = "peach:security:user:context:";

    /**
     * 获取用户全局授权版本读模型键。
     * @param userId 用户业务ID
     * @return 用户版本键
     */
    public static String userAuthVersionKey(String userId) {
        return USER_AUTH_VERSION_PREFIX + userId;
    }

    /**
     * 仅接受非负BIGINT对应的规范十进制版本；缺失、阻断及非法值均不代表有效版本。
     * @param value 待验证版本
     * @return 规范且非负时返回true
     */
    public static boolean isValidUserAuthVersion(String value) {
        if (value == null) {
            return false;
        }

        try {
            long version = Long.parseLong(value);
            return version >= 0 && Long.toString(version).equals(value);
        } catch (NumberFormatException exception) {
            return false;
        }
    }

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
