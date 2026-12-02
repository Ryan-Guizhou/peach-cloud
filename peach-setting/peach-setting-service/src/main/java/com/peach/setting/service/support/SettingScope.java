package com.peach.setting.service.support;

import com.peach.common.exception.BusinessException;
import com.peach.common.util.StringUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;

/**
 * 配置归属来自当前可信域，空机构表示租户级配置而非全局配置。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
public final class SettingScope {
    private SettingScope() {
        throw new IllegalStateException("Utility class");
    }

    /** 取得已认证平台或真实租户身份。 */
    public static UserContext actor() {
        UserContext actor = SecurityContextHolder.get();
        if (actor == null || StringUtil.isBlank(actor.getUserId())
                || !("PLATFORM".equals(actor.getAuthDomain()) || "TENANT".equals(actor.getAuthDomain()))
                || ("TENANT".equals(actor.getAuthDomain()) && StringUtil.isBlank(actor.getTenantId()))) {
            throw new BusinessException("Authenticated setting scope is required");
        }
        return actor;
    }

    /** 非空域键，平台不是虚拟租户。 */
    public static String domainKey() {
        UserContext actor = actor();
        return "PLATFORM".equals(actor.getAuthDomain()) ? "PLATFORM" : "TENANT:" + actor.getTenantId();
    }

    /** 配置写入范围，既有机构配置保持机构归属。 */
    public static String scopeRef() {
        UserContext actor = actor();
        return "PLATFORM".equals(actor.getAuthDomain()) ? "PLATFORM"
                : StringUtil.isBlank(actor.getOrgId()) ? "TENANT" : "ORG:" + actor.getOrgId();
    }

    /** 真实租户ID，平台域返回空。 */
    public static String tenantId() {
        return "TENANT".equals(actor().getAuthDomain()) ? actor().getTenantId() : null;
    }

    /** 可空的真实工作机构。 */
    public static String orgId() {
        return "TENANT".equals(actor().getAuthDomain()) ? actor().getOrgId() : null;
    }
}
