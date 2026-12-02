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

    public static String type() {
        if ("PLATFORM".equals(SettingScope.actor().getAuthDomain())) {
            return "PLATFORM";
        }
        return SettingScope.orgId() == null ? "TENANT" : "ORG";
    }

    public static String ref() {
        return switch (type()) {
            case "PLATFORM" -> "PLATFORM";
            case "TENANT" -> SettingScope.tenantId();
            default -> SettingScope.orgId();
        };
    }
}
