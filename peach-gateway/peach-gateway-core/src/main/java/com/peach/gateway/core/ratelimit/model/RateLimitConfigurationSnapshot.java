package com.peach.gateway.core.ratelimit.model;

import com.peach.gateway.core.ratelimit.config.GatewayRateLimitProperties;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 网关限流配置的不可变运行时快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
public record RateLimitConfigurationSnapshot(
        long generation,
        boolean enabled,
        GatewayRateLimitProperties.FailureMode failureMode,
        int maxMatchedRulesPerRequest,
        List<String> trustedProxies,
        RateLimitScriptConfiguration scripts,
        List<RateLimitRule> rules,
        Set<String> allowlistIps,
        Set<String> denylistIps) {

    public RateLimitConfigurationSnapshot {
        if (generation < 0) {
            throw new IllegalArgumentException("Rate limit configuration generation must not be negative");
        }
        Objects.requireNonNull(failureMode, "failureMode");
        if (maxMatchedRulesPerRequest < 1) {
            throw new IllegalArgumentException("maxMatchedRulesPerRequest must be positive");
        }
        trustedProxies = List.copyOf(trustedProxies);
        Objects.requireNonNull(scripts, "scripts");
        rules = List.copyOf(rules);
        allowlistIps = Set.copyOf(allowlistIps);
        denylistIps = Set.copyOf(denylistIps);
    }

    /**
     * 构造无生效规则的初始快照。
     *
     * @return 初始规则快照
     */
    public static RateLimitConfigurationSnapshot empty() {
        return new RateLimitConfigurationSnapshot(
                0L,
                false,
                GatewayRateLimitProperties.FailureMode.FAIL_CLOSED,
                32,
                List.of(),
                RateLimitScriptConfiguration.empty(),
                List.of(),
                Set.of(),
                Set.of());
    }
}
