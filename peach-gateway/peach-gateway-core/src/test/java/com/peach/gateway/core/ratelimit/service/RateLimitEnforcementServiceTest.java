package com.peach.gateway.core.ratelimit.service;

import com.peach.gateway.core.ratelimit.config.GatewayRateLimitProperties;
import com.peach.gateway.core.ratelimit.model.RateLimitAlgorithm;
import com.peach.gateway.core.ratelimit.model.RateLimitCheckResult;
import com.peach.gateway.core.ratelimit.model.RateLimitDecision;
import com.peach.gateway.core.ratelimit.model.RateLimitScope;
import com.peach.gateway.core.ratelimit.script.RateLimitScriptRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 限流规则编排测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
class RateLimitEnforcementServiceTest {

    /**
     * 验证按优先级遇到首个拒绝即停止。
     */
    @Test
    void shouldStopAtFirstRejectedRuleInPriorityOrder() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setRules(List.of(
                rule("global", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 10),
                rule("ip", RateLimitScope.IP, RateLimitAlgorithm.FIXED_WINDOW, 20)));

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");
        when(executor.execute(any(), anyString(), anyString()))
                .thenReturn(Mono.just(new RateLimitDecision(true, 5, 1000, 0, 10)))
                .thenReturn(Mono.just(new RateLimitDecision(false, 0, 1000, 1500, 10)));

        RateLimitEnforcementService service = service(properties, executor, ipResolver, metrics);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.REJECTED);
        assertThat(result.rule().id()).isEqualTo("ip");
        verify(executor, Mockito.times(2)).execute(any(), anyString(), anyString());
    }

    /**
     * 验证规则计算前拒绝黑名单地址。
     */
    @Test
    void shouldRejectDenylistedClientIpBeforeEvaluatingRules() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setDenylistIps(List.of("192.0.2.10"));
        properties.setRules(List.of(
                rule("global", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 10)));

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");

        RateLimitEnforcementService service = service(properties, executor, ipResolver, metrics);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.BLOCKED);
        verify(executor, never()).execute(any(), anyString(), anyString());
    }

    /**
     * 验证白名单地址跳过限流规则。
     */
    @Test
    void shouldBypassAllRulesForAllowlistedIp() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setAllowlistIps(List.of("192.0.2.10"));
        properties.setRules(List.of(
                rule("global", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 10)));

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");

        RateLimitEnforcementService service = service(properties, executor, ipResolver, metrics);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.ALLOWED);
        verify(executor, never()).execute(any(), anyString(), anyString());
    }

    /**
     * 验证无规则匹配时放行。
     */
    @Test
    void shouldAllowWhenNoRuleMatches() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setRules(List.of());

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");

        RateLimitEnforcementService service = service(properties, executor, ipResolver, metrics);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.ALLOWED);
        verify(executor, never()).execute(any(), anyString(), anyString());
    }

    /**
     * 验证脚本未全部就绪时返回不可用以应用故障策略。
     */
    @Test
    void shouldReturnUnavailableUntilAllScriptsAreReadySoFailureModeCanBeApplied() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setRules(List.of(
                rule("global", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 10)));

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        RateLimitScriptRepository scriptRepository = mock(RateLimitScriptRepository.class);
        when(scriptRepository.getScripts(any())).thenReturn(Map.of());
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");

        RateLimitEnforcementService service = new RateLimitEnforcementService(
                new RateLimitRuleRegistry(properties), new RateLimitRuleMatcher(), new RateLimitKeyFactory(),
                executor, ipResolver, metrics, scriptRepository);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.UNAVAILABLE);
        assertThat(result.reason()).isEqualTo("rate-limit-scripts-not-ready");
        verify(ipResolver).resolve(any(), any());
        verify(executor, never()).execute(any(), anyString(), anyString());
        verify(metrics).recordPolicy("scripts-not-ready");
    }

    /**
     * 验证评估沿用执行前捕获的脚本快照。
     */
    @Test
    void shouldExecuteWithTheScriptSnapshotCapturedBeforeRuleEvaluation() throws Exception {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setRules(List.of(
                rule("global", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 1)));

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        RateLimitScriptRepository scriptRepository = mock(RateLimitScriptRepository.class);
        Map<RateLimitAlgorithm, String> oldScripts = scriptSources();
        Map<RateLimitAlgorithm, String> newScripts = Map.of(
                RateLimitAlgorithm.FIXED_WINDOW, "new-fixed",
                RateLimitAlgorithm.SLIDING_WINDOW_LOG, "new-log",
                RateLimitAlgorithm.SLIDING_WINDOW_COUNTER, "new-counter",
                RateLimitAlgorithm.TOKEN_BUCKET, "new-token-bucket",
                RateLimitAlgorithm.LEAKY_BUCKET, "new-leaky",
                RateLimitAlgorithm.GCRA, "new-gcra");
        AtomicReference<Map<RateLimitAlgorithm, String>> activeScripts = new AtomicReference<>(oldScripts);
        when(scriptRepository.getScripts(any())).thenAnswer(invocation -> activeScripts.get());
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");
        when(executor.execute(any(), anyString(), anyString()))
                .thenReturn(Mono.just(new RateLimitDecision(true, 9, 1000, 0, 10)));

        RateLimitEnforcementService service = new RateLimitEnforcementService(
                new RateLimitRuleRegistry(properties), new RateLimitRuleMatcher(), new RateLimitKeyFactory(),
                executor, ipResolver, metrics, scriptRepository);

        CompletableFuture<RateLimitCheckResult> resultFuture = service.check(exchange()).toFuture();
        activeScripts.set(newScripts);
        RateLimitCheckResult result = resultFuture.get(3, TimeUnit.SECONDS);

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.ALLOWED);
        verify(executor).execute(any(), anyString(), eq(oldScripts.get(RateLimitAlgorithm.TOKEN_BUCKET)));
    }

    /**
     * 验证错误刷新不会改变命中规则上限。
     */
    @Test
    void shouldKeepPreviousMatchedRuleCapWhenInvalidRefreshIsRejected() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setMaxMatchedRulesPerRequest(32);
        properties.setRules(List.of(
                rule("first", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 1),
                rule("second", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 2)));
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);

        properties.setMaxMatchedRulesPerRequest(0);
        assertThatThrownBy(registry::refresh)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("max-matched-rules-per-request");

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        RateLimitScriptRepository scriptRepository = mock(RateLimitScriptRepository.class);
        when(scriptRepository.getScripts(any())).thenReturn(scriptSources());
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");
        when(executor.execute(any(), anyString(), anyString()))
                .thenReturn(Mono.just(new RateLimitDecision(true, 8, 1000, 0, 10)));

        RateLimitEnforcementService service = new RateLimitEnforcementService(registry,
                new RateLimitRuleMatcher(), new RateLimitKeyFactory(), executor,
                ipResolver, metrics, scriptRepository);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.ALLOWED);
        verify(executor, Mockito.times(2)).execute(any(), anyString(), anyString());
    }

    /**
     * 验证命中数超限时不访问 Redis。
     */
    @Test
    void shouldStopBeforeRedisWhenMatchedRulesExceedRequestCap() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        properties.setMaxMatchedRulesPerRequest(1);
        properties.setRules(List.of(
                rule("first", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 1),
                rule("second", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET, 2)));

        RedisRateLimitExecutor executor = mock(RedisRateLimitExecutor.class);
        TrustedProxyClientIpResolver ipResolver = mock(TrustedProxyClientIpResolver.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        when(ipResolver.resolve(any(), any())).thenReturn("192.0.2.10");

        RateLimitEnforcementService service = service(properties, executor, ipResolver, metrics);
        RateLimitCheckResult result = service.check(exchange()).block(Duration.ofSeconds(3));

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(RateLimitCheckResult.Status.UNAVAILABLE);
        assertThat(result.reason()).isEqualTo("matched-rules-exceeded");
        verify(executor, never()).execute(any(), anyString(), anyString());
        verify(metrics).recordPolicy("matched-rules-exceeded");
    }

    /**
     * 提供测试算法所需的脚本内容。
     *
     * @return 测试脚本映射
     */
    private Map<RateLimitAlgorithm, String> scriptSources() {
        return Map.of(
                RateLimitAlgorithm.FIXED_WINDOW, "return redis.call('GET', KEYS[1])",
                RateLimitAlgorithm.SLIDING_WINDOW_LOG, "return redis.call('GET', KEYS[1])",
                RateLimitAlgorithm.SLIDING_WINDOW_COUNTER, "return redis.call('GET', KEYS[1])",
                RateLimitAlgorithm.TOKEN_BUCKET, "return redis.call('GET', KEYS[1])",
                RateLimitAlgorithm.LEAKY_BUCKET, "return redis.call('GET', KEYS[1])",
                RateLimitAlgorithm.GCRA, "return redis.call('GET', KEYS[1])");
    }

    /**
     * 装配测试使用的规则执行服务。
     *
     * @param properties 组件配置
     * @param executor 执行器
     * @param ipResolver 地址解析器
     * @param metrics 指标收集器
     * @return 规则执行服务
     */
    private RateLimitEnforcementService service(GatewayRateLimitProperties properties,
                                                RedisRateLimitExecutor executor,
                                                TrustedProxyClientIpResolver ipResolver,
                                                RateLimitMetrics metrics) {
        RateLimitScriptRepository scriptRepository = mock(RateLimitScriptRepository.class);
        when(scriptRepository.getScripts(any())).thenReturn(scriptSources());
        return new RateLimitEnforcementService(new RateLimitRuleRegistry(properties),
                new RateLimitRuleMatcher(), new RateLimitKeyFactory(), executor,
                ipResolver, metrics, scriptRepository);
    }

    /**
     * 准备带优先级的测试规则。
     *
     * @param id 目标标识
     * @param scope 生效范围
     * @param algorithm 算法名称
     * @param priority 执行优先级
     * @return 测试规则属性
     */
    private GatewayRateLimitProperties.RuleProperties rule(String id, RateLimitScope scope,
                                                            RateLimitAlgorithm algorithm, int priority) {
        GatewayRateLimitProperties.RuleProperties rule = new GatewayRateLimitProperties.RuleProperties();
        rule.setId(id);
        rule.setScope(scope);
        rule.setAlgorithm(algorithm);
        rule.setPriority(priority);
        rule.setBurstCapacity(10);
        rule.setLimit(10);
        rule.setWindow(Duration.ofSeconds(1));
        return rule;
    }

    /**
     * 创建规则匹配所需的请求。
     *
     * @return 模拟请求
     */
    private MockServerWebExchange exchange() {
        return MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders/1")
                        .remoteAddress(new InetSocketAddress("192.0.2.10", 8080))
                        .build());
    }
}
