package com.peach.gateway.core.filter;

import com.peach.gateway.core.config.GatewaySaTokenProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 认证基础设施故障响应回归测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/20 00:00
 */
class GatewayAuthorizationGlobalFilterTest {

    /**
     * 验证登录后的机构切换可以刷新自身权限，不依赖旧业务资源缓存。
     */
    @Test
    void shouldAllowAuthenticatedContextRefreshWithoutBusinessResources() {
        GatewayAuthorizationGlobalFilter filter = new GatewayAuthorizationGlobalFilter(
                new GatewaySaTokenProperties(), mock(ObjectProvider.class), null);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/switchContext").build());
        Mono<Boolean> result = ReflectionTestUtils.invokeMethod(filter, "checkApiPermission",
                "user-id", "POST", "/api/auth/switchContext", exchange);
        assertThat(result).isNotNull();
        assertThat(result.block(Duration.ofSeconds(3))).isTrue();
    }

    /**
     * 验证权限缓存不可用时受保护业务接口保持拒绝访问。
     */
    @Test
    void shouldRejectBusinessRequestsWhenPermissionCacheIsUnavailable() {
        GatewayAuthorizationGlobalFilter filter = new GatewayAuthorizationGlobalFilter(
                new GatewaySaTokenProperties(), mock(ObjectProvider.class), null);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/user/pageList").build());
        Mono<Boolean> result = ReflectionTestUtils.invokeMethod(filter, "checkApiPermission",
                "user-id", "POST", "/api/auth/user/pageList", exchange);
        assertThat(result).isNotNull();
        assertThat(result.block(Duration.ofSeconds(3))).isFalse();
    }

    @Test
    void shouldReturn503WithoutInvalidatingLoginWhenRedisIsUnavailable() {
        assertFailure(new RedisConnectionFailureException("Redis unavailable"),
                HttpStatus.SERVICE_UNAVAILABLE, "Authentication service unavailable");
    }

    @Test
    void shouldReturn500ForUnexpectedAuthenticationFailure() {
        assertFailure(new IllegalStateException("Internal failure"),
                HttpStatus.INTERNAL_SERVER_ERROR, "Authentication service error");
    }

    /**
     * 断言认证失败映射为预期HTTP状态和安全错误摘要。
     *
     * @param failure 模拟基础设施异常
     * @param status 预期HTTP状态
     * @param message 预期安全摘要
     */
    private void assertFailure(Throwable failure, HttpStatus status, String message) {
        GatewayAuthorizationGlobalFilter filter = new GatewayAuthorizationGlobalFilter(
                new GatewaySaTokenProperties(), mock(ObjectProvider.class), null);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/auth/profile").build());
        Mono<Void> response = ReflectionTestUtils.invokeMethod(filter, "handleAuthenticationError",
                exchange, "GET", "/api/auth/profile", failure);
        assertThat(response).isNotNull();
        response.block(Duration.ofSeconds(3));
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(status);
        assertThat(exchange.getResponse().getBodyAsString().block()).contains(message);
    }
}
