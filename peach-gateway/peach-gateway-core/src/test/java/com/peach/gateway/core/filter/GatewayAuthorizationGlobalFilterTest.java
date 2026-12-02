package com.peach.gateway.core.filter;

import com.peach.common.constant.SaTokenConstant;
import com.peach.gateway.core.config.GatewaySaTokenProperties;
import com.peach.gateway.core.security.GatewayTokenContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 认证与权限基础设施故障响应回归测试，防止受保护请求在授权存储缺失时继续转发。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/20
 */
class GatewayAuthorizationGlobalFilterTest {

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
     * 验证权限存储缺失时受保护请求被拒绝。
     */
    @Test
    void shouldRejectProtectedRequestWhenPermissionStoreIsMissing() {
        GatewayAuthorizationGlobalFilter filter = new GatewayAuthorizationGlobalFilter(
                new GatewaySaTokenProperties(), mock(ObjectProvider.class), null);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/auth/profile").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);

        filter.filter(exchange, chain).block(Duration.ofSeconds(3));

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(exchange.getResponse().getBodyAsString().block(Duration.ofSeconds(3)))
                .contains("Authorization service unavailable");
        verifyNoInteractions(chain);
    }

    /**
     * 验证权限存储缺失时显式公开接口仍然可用，且下游不会收到伪造的身份请求头。
     */
    @Test
    void shouldKeepExplicitPublicEndpointAvailableWhenPermissionStoreIsMissing() {
        GatewayAuthorizationGlobalFilter filter = new GatewayAuthorizationGlobalFilter(
                new GatewaySaTokenProperties(), mock(ObjectProvider.class), null);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login")
                        .header("X-Peach-Service-Signature", "untrusted")
                        .header("X-Peach-Target-Tenant", "untrusted")
                        .header("X-User-Id", "untrusted")
                        .header("X-Tenant-Id", "untrusted")
                        .header("X-Org-Id", "untrusted")
                        .header("X-Request-Id", "request-id")
                        .build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block(Duration.ofSeconds(3));

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(chain).filter(captor.capture());
        var request = captor.getValue().getRequest();
        assertThat(request.getURI()).isEqualTo(exchange.getRequest().getURI());
        assertThat(request.getMethod()).isEqualTo(exchange.getRequest().getMethod());
        assertThat(request.getHeaders()).doesNotContainKeys("X-Peach-Service-Signature",
                "X-Peach-Target-Tenant", "X-User-Id", "X-Tenant-Id", "X-Org-Id");
        assertThat(request.getHeaders().getFirst("X-Request-Id")).isEqualTo("request-id");
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    /**
     * 验证缺少作用域上下文时拒绝接口授权。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldRejectApiPermissionWhileScopeContextIsMissing() {
        var redis = mock(ReactiveStringRedisTemplate.class);
        ObjectProvider<ReactiveStringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(redis);
        ReactiveValueOperations<String, String> values = mock(ReactiveValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user"))).thenReturn(Mono.just("0"));
        when(redis.hasKey(SaTokenConstant.userContextCacheKey("user", "tenant-a", "org-a")))
                .thenReturn(Mono.just(false));
        var filter = new GatewayAuthorizationGlobalFilter(new GatewaySaTokenProperties(), provider, null);

        Mono<Boolean> allowed = ReflectionTestUtils.invokeMethod(filter, "checkApiPermissionForContext",
                "user", new GatewayTokenContext("tenant-a", "org-a", "0"), "GET:/api/orders", "GET", "/api/orders");

        assertThat(allowed).isNotNull();
        assertThat(allowed.block(Duration.ofSeconds(3))).isFalse();
        verify(redis, never()).opsForSet();
    }

    /**
     * 验证账号授权版本阻断或过期时不会继续读取权限。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldRejectBlockedOrStaleAccountVersionBeforeReadingPermissions() {
        var redis = mock(ReactiveStringRedisTemplate.class);
        ObjectProvider<ReactiveStringRedisTemplate> provider = mock(ObjectProvider.class);
        ReactiveValueOperations<String, String> values = mock(ReactiveValueOperations.class);
        when(provider.getIfAvailable()).thenReturn(redis);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user")))
                .thenReturn(Mono.just("BLOCKED:0"), Mono.just("1"), Mono.empty());
        var filter = new GatewayAuthorizationGlobalFilter(new GatewaySaTokenProperties(), provider, null);

        for (int index = 0; index < 3; index++) {
            Mono<Boolean> allowed = ReflectionTestUtils.invokeMethod(filter, "checkApiPermissionForContext",
                    "user", new GatewayTokenContext("tenant-a", "org-a", "0"),
                    "GET:/api/orders", "GET", "/api/orders");
            assertThat(allowed.block(Duration.ofSeconds(3))).isFalse();
        }

        verify(redis, never()).opsForSet();
    }

    /**
     * 验证认证基础设施异常被映射为安全的响应状态和消息。
     * @param failure 认证异常
     * @param status 预期 HTTP 状态码
     * @param message 预期安全消息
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
