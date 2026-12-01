package com.peach.satoken.constant;

import com.peach.common.constant.SaTokenConstant;

/**
 * Satoken常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
public final class SatokenConstant {

    private SatokenConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 全局用户基础资料 Hash 缓存 Key 前缀，不保存权限作用域。
     */
    public static final String USER_PROFILE_CACHE_PREFIX = "peach:security:user:profile:";

    /** 按用户、租户及机构隔离的上下文缓存 Key 前缀。 */
    public static final String USER_CONTEXT_CACHE_PREFIX = SaTokenConstant.USER_CONTEXT_CACHE_PREFIX;

    /** 按用户、租户及机构隔离的按钮授权缓存 Key 前缀。 */
    public static final String USER_BUTTON_RESOURCE_CACHE_PREFIX = "peach:security:user:button-resources:";

    /**
     * 生成已验证用户及租户机构范围的上下文缓存键。
     * @param userId 用户业务 ID
     * @param tenantId 租户业务 ID
     * @param orgId 机构业务 ID
     * @return 当前作用域缓存键
     */
    public static String userContextCacheKey(String userId, String tenantId, String orgId) {
        return SaTokenConstant.userContextCacheKey(userId, tenantId, orgId);
    }

    /**
     * 生成已验证用户及租户机构范围的按钮权限缓存键。
     * @param userId 用户业务 ID
     * @param tenantId 租户业务 ID
     * @param orgId 机构业务 ID
     * @return 当前作用域按钮授权键
     */
    public static String userButtonResourceCacheKey(String userId, String tenantId, String orgId) {
        return USER_BUTTON_RESOURCE_CACHE_PREFIX + userId + ":" + tenantId + ":" + orgId;
    }

    /**
     * 用户上下文 Hash 字段：用户ID。
     */
    public static final String USER_PROFILE_FIELD_USER_ID = "userId";

    /**
     * 用户上下文 Hash 字段：用户编码。
     */
    public static final String USER_PROFILE_FIELD_USER_CODE = "userCode";

    /**
     * 用户上下文 Hash 字段：用户名称。
     */
    public static final String USER_PROFILE_FIELD_USER_NAME = "userName";

    /**
     * 用户上下文 Hash 字段：租户ID。
     */
    public static final String USER_PROFILE_FIELD_TENANT_ID = "tenantId";

    /**
     * 用户上下文 Hash 字段：租户名称。
     */
    public static final String USER_PROFILE_FIELD_TENANT_NAME = "tenantName";

    /**
     * 用户上下文 Hash 字段：组织ID。
     */
    public static final String USER_PROFILE_FIELD_ORG_ID = "orgId";

    /**
     * 用户上下文 Hash 字段：组织编码。
     */
    public static final String USER_PROFILE_FIELD_ORG_CODE = "orgCode";

    /**
     * 用户上下文 Hash 字段：组织名称。
     */
    public static final String USER_PROFILE_FIELD_ORG_NAME = "orgName";

    /**
     * 用户上下文 Hash 字段：语言。
     */
    public static final String USER_PROFILE_FIELD_LANG = "lang";

    /**
     * 用户上下文 Hash 字段：上下文版本号。
     */
    public static final String USER_PROFILE_FIELD_CONTEXT_VERSION = "contextVersion";

}
