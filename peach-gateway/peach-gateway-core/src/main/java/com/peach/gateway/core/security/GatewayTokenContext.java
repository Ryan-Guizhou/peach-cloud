package com.peach.gateway.core.security;

/**
 * 当前 Sa-Token 凭证对应的机构业务上下文。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/6 00:00
 */
public record GatewayTokenContext(String orgId) {
}
