package com.peach.gateway.core.security;

import cn.dev33.satoken.reactor.context.SaReactorSyncHolder;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 网关 Token Session 租户上下文解析测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/06
 */
class GatewayTokenContextResolverTest {

    private final GatewayTokenContextResolver resolver = new GatewayTokenContextResolver();

    @Test
    void shouldReturnEmptyWhenTenantContextIsMissing() {
        assertThat(resolver.toContext(new SaSession()).blockOptional()).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenOrganizationContextIsMissing() {
        SaSession session = new SaSession("token-session-missing-org");
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, "tenant-a");

        assertThat(resolver.toContext(session).blockOptional()).isEmpty();
    }

    @Test
    void shouldResolveTenantAndOrganizationFromTokenSession() {
        SaSession session = new SaSession("token-session-complete");
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, "tenant-a");
        session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-a");
        session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "1");
        session.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, "0");

        assertThat(resolver.toContext(session).block())
                .isEqualTo(new GatewayTokenContext("tenant-a", "org-a", "0"));
    }

    /**
     * 验证缺失或非法上下文版本时拒绝解析。
     */
    @Test
    void shouldRejectMissingOrInvalidContextVersion() {
        SaSession session = new SaSession("token-session-invalid-version");
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, "tenant-a");
        session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-a");

        assertThat(resolver.toContext(session).blockOptional()).isEmpty();
        session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "0");
        assertThat(resolver.toContext(session).blockOptional()).isEmpty();
        session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "invalid");
        assertThat(resolver.toContext(session).blockOptional()).isEmpty();
    }

    /**
     * 验证缺失或已阻断账号版本时拒绝解析。
     */
    @Test
    void shouldRejectMissingOrBlockedAccountVersion() {
        SaSession session = new SaSession("token-session-missing-account-version");
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, "tenant-a");
        session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-a");
        session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "1");

        assertThat(resolver.toContext(session).blockOptional()).isEmpty();
        session.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, "BLOCKED:0");
        assertThat(resolver.toContext(session).blockOptional()).isEmpty();
    }

    /**
     * 验证独立设备令牌的租户上下文及租户切换效果。
     */
    @Test
    void shouldResolveTenantFromIndependentDeviceTokensAndReflectTenantSwitches() {
        String loginId = "token-context-" + UUID.randomUUID();
        String tokenA = loginWithTenantContext(loginId, "device-a", "tenant-a", "org-a");
        String tokenB = loginWithTenantContext(loginId, "device-b", "tenant-b", "org-b");

        try {
            assertThat(resolveCurrentToken(tokenA))
                    .isEqualTo(new GatewayTokenContext("tenant-a", "org-a", "0"));
            assertThat(resolveCurrentToken(tokenB))
                    .isEqualTo(new GatewayTokenContext("tenant-b", "org-b", "0"));

            updateCurrentTokenContext(tokenB, "tenant-c", "org-c");

            assertThat(resolveCurrentToken(tokenB))
                    .isEqualTo(new GatewayTokenContext("tenant-c", "org-c", "0"));
            assertThat(resolveCurrentToken(tokenA))
                    .isEqualTo(new GatewayTokenContext("tenant-a", "org-a", "0"));
        } finally {
            logoutLoginId(loginId);
        }
    }
    /**
     * 验证当前令牌的会话上下文被清除后无法解析租户。
     */
    @Test
    void shouldNotResolveTenantWhenCurrentTokenSessionContextIsCleared() {
        String loginId = "token-context-clear-" + UUID.randomUUID();
        String token = loginWithTenantContext(loginId, "device-a", "tenant-a", "org-a");

        try {
            assertThat(resolveCurrentToken(token)).isNotNull();

            updateCurrentTokenContext(token, "", "");

            assertThat(resolveCurrentToken(token)).isNull();
        } finally {
            logoutLoginId(loginId);
        }
    }
    @Test
    void shouldKeepTenantContextIsolatedBetweenTokenSessions() {
        SaSession first = new SaSession("token-session-device-a");
        SaSession second = new SaSession("token-session-device-b");
        first.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, "tenant-a");
        first.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-a");
        second.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, "tenant-b");
        second.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-b");
        first.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "1");
        first.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, "0");
        second.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "2");
        second.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, "0");

        assertThat(resolver.toContext(first).block().tenantId()).isEqualTo("tenant-a");
        assertThat(resolver.toContext(second).block().tenantId()).isEqualTo("tenant-b");
    }
    private String loginWithTenantContext(String loginId,
                                          String device,
                                          String tenantId,
                                          String orgId) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/auth/login").build());
        SaReactorSyncHolder.setContext(exchange);
        try {
            StpUtil.login(loginId, new SaLoginParameter()
                    .setIsConcurrent(true)
                    .setIsShare(false)
                    .setDeviceId(device));
            String token = StpUtil.getTokenValue();
            setTenantContext(StpUtil.getTokenSession(), tenantId, orgId);
            return token;
        } finally {
            SaReactorSyncHolder.clearContext();
        }
    }

    private void updateCurrentTokenContext(String token, String tenantId, String orgId) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/context")
                        .header(StpUtil.getTokenName(), token)
                        .build());
        SaReactorSyncHolder.setContext(exchange);
        try {
            setTenantContext(StpUtil.getTokenSession(), tenantId, orgId);
        } finally {
            SaReactorSyncHolder.clearContext();
        }
    }

    private void logoutLoginId(String loginId) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/auth/logout").build());
        SaReactorSyncHolder.setContext(exchange);
        try {
            StpUtil.logout(loginId);
        } finally {
            SaReactorSyncHolder.clearContext();
        }
    }

    /**
     * 为测试令牌设置指定租户和机构上下文。
     * @param session 令牌会话
     * @param tenantId 租户标识
     * @param orgId 机构标识
     */
    private void setTenantContext(SaSession session, String tenantId, String orgId) {
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, tenantId);
        session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, orgId);
        session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "1");
        session.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, "0");
    }

    private GatewayTokenContext resolveCurrentToken(String token) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders")
                        .header(StpUtil.getTokenName(), token)
                        .build());
        SaReactorSyncHolder.setContext(exchange);
        try {
            return resolver.resolve(exchange).block(Duration.ofSeconds(3));
        } finally {
            SaReactorSyncHolder.clearContext();
        }
    }


}
