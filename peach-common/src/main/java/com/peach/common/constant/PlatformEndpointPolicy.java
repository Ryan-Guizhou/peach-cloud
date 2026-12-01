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
        return method != null && path != null && ALLOWED.contains(method + ":" + servicePath(path));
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
        return normalized.equals("/auth/platform") || normalized.startsWith("/auth/platform/");
    }

    /**
     * 仅移除网关明确的/api前缀，不解码、折叠或接受路径变形。
     * @param path 请求路径
     * @return 服务端路径
     */
    private static String servicePath(String path) {
        return path.startsWith("/api/auth/") ? path.substring(4) : path;
    }
}
