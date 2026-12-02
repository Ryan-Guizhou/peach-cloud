package com.peach.common.constant;

import java.util.Set;

/**
 * 平台域首批已实现治理入口的精确路由边界。
 * 不允许平台凭证进入客户业务 API，业务服务仍须独立验证持久平台角色和成员版本。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
public final class PlatformEndpointPolicy {

    /** 固定受保护治理能力及本人的账号操作，不使用路径通配符。 */
    private static final Set<String> ALLOWED = Set.of(
            "POST:/auth/platform/tenant/pageList",
            "GET:/auth/platform/tenant/selectById",
            "POST:/auth/platform/tenant/add",
            "POST:/auth/platform/tenant/update",
            "POST:/auth/platform/tenant/status",
            "POST:/auth/platform/tenant/capability/pageList",
            "POST:/auth/platform/tenant/capability/status",
            "DELETE:/auth/platform/tenant/delete",
            "POST:/auth/platform/member/pageList",
            "POST:/auth/platform/member/appoint",
            "POST:/auth/platform/member/status",
            "POST:/auth/platform/catalog/function/pageList",
            "POST:/auth/platform/catalog/function/add",
            "POST:/auth/platform/catalog/function/update",
            "DELETE:/auth/platform/catalog/function/delete",
            "POST:/auth/platform/catalog/resource/pageList",
            "POST:/auth/platform/catalog/resource/add",
            "POST:/auth/platform/catalog/resource/update",
            "DELETE:/auth/platform/catalog/resource/delete",
            "POST:/auth/platform/catalog/menu/pageList",
            "GET:/auth/platform/catalog/menu/selectById",
            "POST:/auth/platform/catalog/menu/add",
            "POST:/auth/platform/catalog/menu/update",
            "DELETE:/auth/platform/catalog/menu/delete",
            "POST:/auth/platform/catalog/router/pageList",
            "GET:/auth/platform/catalog/router/selectById",
            "POST:/auth/platform/catalog/router/add",
            "POST:/auth/platform/catalog/router/update",
            "DELETE:/auth/platform/catalog/router/delete",
            "GET:/auth/profile",
            "POST:/auth/profile/basic",
            "POST:/auth/changePassword",
            "POST:/auth/switchContext",
            "POST:/auth/logout"
    );

    /** 两域本人操作不授予任何客户记录访问许可。 */
    private static final Set<String> ACCOUNT = Set.of(
            "GET:/auth/profile", "POST:/auth/profile/basic", "POST:/auth/profile/avatar", "POST:/auth/profile/avatar/upload",
            "GET:/auth/profile/avatar/history", "POST:/auth/profile/avatar/current", "DELETE:/auth/profile/avatar",
            "POST:/auth/changePassword", "POST:/auth/switchContext", "POST:/auth/logout",
            "GET:/auth/context", "GET:/auth/permissions", "POST:/auth/authorization/evaluate",
            "GET:/auth/security/status", "POST:/auth/security/contact/start", "POST:/auth/security/contact/verify",
            "POST:/file/profile/avatar/upload", "GET:/file/profile/avatar/url", "DELETE:/file/profile/avatar/delete",
            "POST:/fileservice/external/profile/avatar/upload", "GET:/fileservice/external/profile/avatar/url",
            "DELETE:/fileservice/external/profile/avatar/delete"
    );

    private PlatformEndpointPolicy() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 网关及Servlet使用同一精确匹配契约。
     * @param method 请求方法
     * @param path 请求路径
     * @return 是否为已接入的平台或自身账号操作
     */
    public static boolean allows(String method, String path) {
        return method != null && path != null && (ALLOWED.contains(method + ":" + servicePath(path))
                || isAccountOperation(method, path) || isGovernancePath(path)
                || servicePath(path).startsWith("/file/internal/storage/")
                || servicePath(path).startsWith("/setting/dict/")
                || servicePath(path).startsWith("/setting/valueSet/")
                || servicePath(path).startsWith("/setting/multiMessage/")
                || servicePath(path).startsWith("/setting/ipWhitelist/")
                || servicePath(path).startsWith("/auth/loginLog/")
                || servicePath(path).startsWith("/auth/authLog/")
                || servicePath(path).startsWith("/auth/userOperLog/"));
    }

    /**
     * 判断请求是否为两域均可访问的本人账号操作，不授予客户业务数据权限。
     * @param method 请求方法
     * @param path 请求路径
     * @return 是否为本人账号操作
     */
    public static boolean isAccountOperation(String method, String path) {
        return method != null && path != null && (ACCOUNT.contains(method + ":" + servicePath(path))
                || ("POST".equals(method) && servicePath(path).matches("/auth/profile/avatar/[A-Za-z0-9_-]{1,64}/select")));
    }

    /**
     * 平台专属治理接口；租户令牌无论资源开关状态均不能访问。
     * @param path 请求路径
     * @return 是否属于平台治理域
     */
    public static boolean isGovernancePath(String path) {
        if (path == null) {
            return false;
        }

        String normalized = servicePath(path);
        return normalized.equals("/auth/platform") || normalized.startsWith("/auth/platform/")
                || normalized.startsWith("/scheduled/") || normalized.startsWith("/monitor/")
                || normalized.startsWith("/generator/");
    }

    /**
     * 仅移除网关明确的/api前缀，不解码、折叠或接受路径变形。
     * @param path 请求路径
     * @return 服务端路径
     */
    private static String servicePath(String path) {
        return path.startsWith("/api/") ? path.substring(4) : path;
    }
}
