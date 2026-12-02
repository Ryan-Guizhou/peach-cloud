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
import java.util.List;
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

    /** 模拟有效的全局授权修订。 */
    private static final String GLOBAL_REVISION = "1:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

    /** 模拟有效的租户授权修订。 */
    private static final String TENANT_REVISION = "2:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

    /** 避免测试期间快照自然到期。 */
    private static final String VALID_UNTIL = Long.toString(Long.MAX_VALUE);

    private final GatewayTokenContextResolver resolver = new GatewayTokenContextResolver();

    @Test
    void shouldReturnEmptyWhenTenantContextIsMissing() {
        assertThat(resolver.toContext(new SaSession()).blockOptional()).isEmpty();
    }

    /**
     * 验证租户未启用机构范围时，已就绪的授权快照仍可恢复租户上下文。
     */
    @Test
    void shouldReturnTenantContextWithoutOrganizationWhenSnapshotIsReady() {
        SaSession session = new SaSession("token-session-missing-org");
        setTenantContext(session, "tenant-a", "");

        assertThat(resolver.toContext(session).block()).isEqualTo(expectedContext("tenant-a", null));
    }

    @Test
    void shouldResolveTenantAndOrganizationFromTokenSession() {
        SaSession session = new SaSession("token-session-complete");
        setTenantContext(session, "tenant-a", "org-a");

        assertThat(resolver.toContext(session).block())
                .isEqualTo(expectedContext("tenant-a", "org-a"));
    }

    /**
     * 验证缺失或非法上下文版本时拒绝解析。
     */
    @Test
    void shouldRejectMissingOrInvalidContextVersion() {
        SaSession session = new SaSession("token-session-invalid-version");
        setTenantContext(session, "tenant-a", "org-a");
        session.delete(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION);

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
        setTenantContext(session, "tenant-a", "org-a");
        session.delete(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION);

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
                    .isEqualTo(expectedContext("tenant-a", "org-a"));
            assertThat(resolveCurrentToken(tokenB))
                    .isEqualTo(expectedContext("tenant-b", "org-b"));

            updateCurrentTokenContext(tokenB, "tenant-c", "org-c");

            assertThat(resolveCurrentToken(tokenB))
                    .isEqualTo(expectedContext("tenant-c", "org-c"));
            assertThat(resolveCurrentToken(tokenA))
                    .isEqualTo(expectedContext("tenant-a", "org-a"));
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
        setTenantContext(first, "tenant-a", "org-a");
        setTenantContext(second, "tenant-b", "org-b");
        second.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, "2");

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
        session.set(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN, "TENANT");
        session.set(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION, GLOBAL_REVISION);
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_REVISION, TENANT_REVISION);
        session.set(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY, "READY");
        session.set(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL, VALID_UNTIL);
        session.set(SaTokenConstant.TOKEN_SESSION_API_PERMISSIONS, List.of());
    }

    /**
     * 构造与已就绪快照对应的完整网关上下文。
     * @param tenantId 租户标识
     * @param orgId 机构标识，NONE 模式允许为空
     * @return 预期网关上下文
     */
    private GatewayTokenContext expectedContext(String tenantId, String orgId) {
        return new GatewayTokenContext(tenantId, orgId, "0", "TENANT", null, null,
                GLOBAL_REVISION, TENANT_REVISION, List.of(), VALID_UNTIL, "READY");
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
