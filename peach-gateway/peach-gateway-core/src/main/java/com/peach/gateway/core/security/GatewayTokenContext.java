package com.peach.gateway.core.security;

/**
 * 当前 Sa-Token 凭证对应的租户业务上下文。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/06
 */
public record GatewayTokenContext(String tenantId, String orgId, String userAuthVersion,
                                  String authDomain, String memberId, String memberVersion) {

    public GatewayTokenContext(String tenantId, String orgId, String userAuthVersion) {
        this(tenantId, orgId, userAuthVersion, "TENANT", null, null);
    }

    /**
     * 判断是否为无租户无机构的平台身份。
     * @return 平台权限域返回true
     */
    public boolean isPlatform() {
        return "PLATFORM".equals(authDomain);
    }
}
