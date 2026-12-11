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
 * 网关 Token Session 机构上下文解析测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/06
 */
class GatewayTokenContextResolverTest {

    private final GatewayTokenContextResolver resolver = new GatewayTokenContextResolver();

    @Test
    void shouldReturnEmptyWhenOrganizationContextIsMissing() {
        assertThat(resolver.toContext(new SaSession()).blockOptional()).isEmpty();
    }

    @Test
    void shouldResolveOrganizationFromTokenSession() {
        SaSession session = new SaSession("token-session-complete");
        session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-a");

        assertThat(resolver.toContext(session).block())
                .isEqualTo(new GatewayTokenContext("org-a"));
    }

    @Test
    void shouldResolveOrganizationFromIndependentDeviceTokensAndReflectSwitches() {
        String loginId = "token-context-" + UUID.randomUUID();
        String tokenA = loginWithOrgContext(loginId, "device-a", "org-a");
        String tokenB = loginWithOrgContext(loginId, "device-b", "org-b");

        try {
            assertThat(resolveCurrentToken(tokenA))
                    .isEqualTo(new GatewayTokenContext("org-a"));
            assertThat(resolveCurrentToken(tokenB))
                    .isEqualTo(new GatewayTokenContext("org-b"));

            updateCurrentTokenContext(tokenB, "org-c");

            assertThat(resolveCurrentToken(tokenB))
                    .isEqualTo(new GatewayTokenContext("org-c"));
            assertThat(resolveCurrentToken(tokenA))
                    .isEqualTo(new GatewayTokenContext("org-a"));
        } finally {
            logoutLoginId(loginId);
        }
    }

    @Test
    void shouldNotResolveContextWhenCurrentTokenSessionContextIsCleared() {
        String loginId = "token-context-clear-" + UUID.randomUUID();
        String token = loginWithOrgContext(loginId, "device-a", "org-a");

        try {
            assertThat(resolveCurrentToken(token)).isNotNull();

            updateCurrentTokenContext(token, "");

            assertThat(resolveCurrentToken(token)).isNull();
        } finally {
            logoutLoginId(loginId);
        }
    }

    @Test
    void shouldKeepOrganizationContextIsolatedBetweenTokenSessions() {
        SaSession first = new SaSession("token-session-device-a");
        SaSession second = new SaSession("token-session-device-b");
        first.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-a");
        second.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, "org-b");

        assertThat(resolver.toContext(first).block().orgId()).isEqualTo("org-a");
        assertThat(resolver.toContext(second).block().orgId()).isEqualTo("org-b");
    }

    private String loginWithOrgContext(String loginId, String device, String orgId) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/auth/login").build());
        SaReactorSyncHolder.setContext(exchange);
        try {
            StpUtil.login(loginId, new SaLoginParameter()
                    .setIsConcurrent(true)
                    .setIsShare(false)
                    .setDeviceId(device));
            String token = StpUtil.getTokenValue();
            setOrgContext(StpUtil.getTokenSession(), orgId);
            return token;
        } finally {
            SaReactorSyncHolder.clearContext();
        }
    }

    private void updateCurrentTokenContext(String token, String orgId) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/context")
                        .header(StpUtil.getTokenName(), token)
                        .build());
        SaReactorSyncHolder.setContext(exchange);
        try {
            setOrgContext(StpUtil.getTokenSession(), orgId);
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

    private void setOrgContext(SaSession session, String orgId) {
        session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, orgId);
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
