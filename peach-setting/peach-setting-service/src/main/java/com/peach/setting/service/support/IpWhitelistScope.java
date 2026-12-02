package com.peach.setting.service.support;

/**
 * IP 附加访问限制的服务器范围，平台不使用虚拟租户。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 01:00
 */
public final class IpWhitelistScope {

    private IpWhitelistScope() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 根据当前可信授权域及机构上下文确定白名单作用域类型。
     * @return 平台、租户或机构作用域类型
     */
    public static String type() {
        if ("PLATFORM".equals(SettingScope.actor().getAuthDomain())) {
            return "PLATFORM";
        }
        return SettingScope.orgId() == null ? "TENANT" : "ORG";
    }

    /**
     * 取得当前白名单作用域对应的业务标识。
     * @return 作用域标识
     */
    public static String ref() {
        return switch (type()) {
            case "PLATFORM" -> "PLATFORM";
            case "TENANT" -> SettingScope.tenantId();
            default -> SettingScope.orgId();
        };
    }
}
