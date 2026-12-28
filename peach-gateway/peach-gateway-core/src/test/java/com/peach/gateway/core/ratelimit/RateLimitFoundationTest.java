package com.peach.gateway.core.ratelimit;

import com.peach.gateway.core.ratelimit.config.GatewayRateLimitProperties;
import com.peach.gateway.core.ratelimit.model.MatchedRateLimitRule;
import com.peach.gateway.core.ratelimit.model.RateLimitAlgorithm;
import com.peach.gateway.core.ratelimit.model.RateLimitRule;
import com.peach.gateway.core.ratelimit.model.RateLimitScope;
import com.peach.gateway.core.ratelimit.script.RateLimitScriptRepository;
import com.peach.gateway.core.ratelimit.service.RateLimitKeyFactory;
import com.peach.gateway.core.ratelimit.service.RateLimitRuleMatcher;
import com.peach.gateway.core.ratelimit.service.RateLimitRuleRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 多算法限流基础能力测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
class RateLimitFoundationTest {

    /**
     * 验证全部内置限流脚本可以加载。
     */
    @Test
    void shouldLoadEveryLocalLuaScript() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = new RateLimitScriptRepository(
                registry, new DefaultResourceLoader());

        repository.reload().block(Duration.ofSeconds(10));

        for (RateLimitAlgorithm algorithm : RateLimitAlgorithm.values()) {
            assertThat(repository.get(algorithm))
                    .as("Lua script for %s", algorithm)
                    .isNotBlank()
                    .contains("redis.call");
        }
    }

    /**
     * 验证不同作用域可以选用不同算法。
     */
    @Test
    void shouldAllowDifferentAlgorithmsForDifferentScopes() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setRules(List.of(
                rule("global-token", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET),
                rule("ip-fixed", RateLimitScope.IP, RateLimitAlgorithm.FIXED_WINDOW),
                uriRule("uri-log", RateLimitAlgorithm.SLIDING_WINDOW_LOG),
                rule("ip-uri-token", RateLimitScope.IP_URI, RateLimitAlgorithm.TOKEN_BUCKET)));

        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);

        assertThat(registry.getRules())
                .extracting(RateLimitRule::algorithm)
                .containsExactly(
                        RateLimitAlgorithm.TOKEN_BUCKET,
                        RateLimitAlgorithm.FIXED_WINDOW,
                        RateLimitAlgorithm.SLIDING_WINDOW_LOG,
                        RateLimitAlgorithm.TOKEN_BUCKET);
    }

    /**
     * 验证规则标识不可重复。
     */
    @Test
    void shouldRejectDuplicateRuleIds() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setRules(List.of(
                rule("duplicate", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET),
                rule("duplicate", RateLimitScope.IP, RateLimitAlgorithm.FIXED_WINDOW)));

        assertThatThrownBy(() -> new RateLimitRuleRegistry(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate rate limit rule id");
    }

    /**
     * 验证拒绝换算后不足一毫秒的窗口。
     */
    @Test
    void shouldRejectWindowThatTruncatesToZeroMilliseconds() {
        GatewayRateLimitProperties.RuleProperties rule =
                rule("short-window", RateLimitScope.GLOBAL, RateLimitAlgorithm.FIXED_WINDOW);
        rule.setWindow(Duration.ofNanos(500_000));

        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setRules(List.of(rule));

        assertThatThrownBy(() -> new RateLimitRuleRegistry(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("outside supported range");
    }

    /**
     * 验证 GCRA 请求权重不能超过突发额度。
     */
    @Test
    void shouldRejectWeightedCostGreaterThanGcraBurst() {
        GatewayRateLimitProperties.RuleProperties rule =
                rule("weighted-gcra", RateLimitScope.GLOBAL, RateLimitAlgorithm.GCRA);
        rule.setBurstCapacity(2);
        rule.setCost(3);

        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setRules(List.of(rule));

        assertThatThrownBy(() -> new RateLimitRuleRegistry(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid rate, capacity or cost");
    }

    /**
     * 验证路径选择不改变 IP 桶的身份。
     */
    @Test
    void shouldApplyPathSelectorsToIpScopeWithoutChangingIpBucketIdentity() {
        GatewayRateLimitProperties.RuleProperties configured =
                rule("login-ip", RateLimitScope.IP, RateLimitAlgorithm.TOKEN_BUCKET);
        configured.setPaths(List.of("/api/auth/login"));
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setRules(List.of(configured));

        RateLimitRule rule = new RateLimitRuleRegistry(properties).getRules().get(0);
        RateLimitRuleMatcher matcher = new RateLimitRuleMatcher();
        MockServerWebExchange loginExchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login").build());
        MockServerWebExchange otherExchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/register").build());

        MatchedRateLimitRule matched = matcher.match(rule, loginExchange, "127.0.0.1").orElseThrow();

        assertThat(matcher.match(rule, otherExchange, "127.0.0.1")).isEmpty();
        assertThat(new RateLimitKeyFactory().create(matched, "127.0.0.1",
                "POST", "/api/auth/login"))
                .isEqualTo(new RateLimitKeyFactory().create(
                        new MatchedRateLimitRule(rule, "/api/auth/register"),
                        "127.0.0.1", "POST", "/api/auth/register"));
    }

    /**
     * 验证算法配置键不依赖本地语言。
     */
    @Test
    void shouldUseLocaleIndependentAlgorithmConfigKeys() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertThat(RateLimitAlgorithm.SLIDING_WINDOW_LOG.getConfigKey())
                    .isEqualTo("sliding-window-log");
        } finally {
            Locale.setDefault(original);
        }
    }

    /**
     * 验证拒绝超出令牌桶容量的成本。
     */
    @Test
    void shouldRejectImpossibleTokenBucketCost() {
        GatewayRateLimitProperties.RuleProperties rule =
                rule("invalid-token", RateLimitScope.GLOBAL, RateLimitAlgorithm.TOKEN_BUCKET);
        rule.setBurstCapacity(2);
        rule.setCost(3);

        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setRules(List.of(rule));

        assertThatThrownBy(() -> new RateLimitRuleRegistry(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid rate, capacity or cost");
    }

    /**
     * 构造限流规则测试数据。
     *
     * @param id 目标标识
     * @param scope 生效范围
     * @param algorithm 算法名称
     * @return 测试规则属性
     */
    private GatewayRateLimitProperties.RuleProperties rule(
            String id, RateLimitScope scope, RateLimitAlgorithm algorithm) {
        GatewayRateLimitProperties.RuleProperties rule = new GatewayRateLimitProperties.RuleProperties();
        rule.setId(id);
        rule.setScope(scope);
        rule.setAlgorithm(algorithm);
        return rule;
    }

    /**
     * 构造按路径选择的限流规则。
     *
     * @param id 目标标识
     * @param algorithm 算法名称
     * @return 路径规则属性
     */
    private GatewayRateLimitProperties.RuleProperties uriRule(String id, RateLimitAlgorithm algorithm) {
        GatewayRateLimitProperties.RuleProperties rule = rule(id, RateLimitScope.URI, algorithm);
        rule.setPaths(List.of("/api/orders/**"));
        return rule;
    }
}
