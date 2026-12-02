package com.peach.common.constant;

/**
 * 服务身份专用入口；历史文件业务路径 internal 不等于服务身份入口。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public final class InternalEndpointPolicy {

    private InternalEndpointPolicy() {
        throw new IllegalStateException("Utility class");
    }

    public static boolean requiresServiceIdentity(String path) {
        if (path == null) {
            return false;
        }
        String normalized = path.startsWith("/api/") ? path.substring(4) : path;
        return normalized.startsWith("/setting/internal/tenant/")
                || normalized.startsWith("/setting/internal/login-config/")
                || normalized.startsWith("/fileservice/external/internal/identity/")
                || normalized.startsWith("/file/internal/identity/")
                || normalized.startsWith("/file/internal/tenant/")
                || normalized.startsWith("/message/internal/tenant/");
    }
}
