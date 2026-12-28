package com.peach.gateway.core.ratelimit.service;

import com.peach.gateway.core.ratelimit.model.RateLimitRule;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 限流指标记录器。指标标签不包含 IP、用户、URI 或规则 ID，避免高基数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Component
@RequiredArgsConstructor
public class RateLimitMetrics {

    private final ObjectProvider<MeterRegistry> registryProvider;

    /**
     * 统计限流脚本重载结果的指标。
     */
    private static final String SCRIPT_RELOAD_METRIC = "peach.gateway.rate.limit.scripts.reloads";

    /**
     * 脚本重载成功的标签值。
     */
    private static final String SCRIPT_RELOAD_SUCCESS = "success";

    /**
     * 脚本重载失败的标签值。
     */
    private static final String SCRIPT_RELOAD_FAILURE = "failure";

    private final AtomicInteger scriptsReady = new AtomicInteger();

    /**
     * 更新脚本就绪状态指标。
     *
     * @param ready 就绪标记
     */
    public void updateScriptReady(boolean ready) {
        scriptsReady.set(ready ? 1 : 0);
        MeterRegistry registry = registryProvider.getIfAvailable();
        if (registry == null || registry.find("peach.gateway.rate.limit.scripts.ready").gauge() != null) {
            return;
        }
        Gauge.builder("peach.gateway.rate.limit.scripts.ready", scriptsReady, AtomicInteger::get)
                .description("1 when every gateway rate limit Lua script is loaded")
                .register(registry);
    }

    /**
     * 统计脚本重新加载结果。
     *
     * @param success 成功标志
     */
    public void recordScriptReload(boolean success) {
        MeterRegistry registry = registryProvider.getIfAvailable();
        if (registry == null) {
            return;
        }
        Counter.builder(SCRIPT_RELOAD_METRIC)
                .description("Gateway rate limit Lua script reload outcomes")
                .tag("outcome", success ? SCRIPT_RELOAD_SUCCESS : SCRIPT_RELOAD_FAILURE)
                .register(registry)
                .increment();
    }

    /**
     * 记录本次限流检查的指标。
     *
     * @param rule 命中规则
     * @param outcome 判定结果
     * @param durationNanos 执行纳秒数
     */
    public void record(RateLimitRule rule, String outcome, long durationNanos) {
        MeterRegistry registry = registryProvider.getIfAvailable();
        if (registry == null) {
            return;
        }
        String scope = rule.scope().name().toLowerCase(Locale.ROOT);
        String algorithm = rule.algorithm().getConfigKey();
        Counter.builder("peach.gateway.rate.limit.requests")
                .description("Gateway rate limit decisions")
                .tag("scope", scope)
                .tag("algorithm", algorithm)
                .tag("outcome", outcome)
                .register(registry)
                .increment();
        Timer.builder("peach.gateway.rate.limit.execution")
                .description("Gateway rate limit Redis execution latency")
                .tag("scope", scope)
                .tag("algorithm", algorithm)
                .publishPercentileHistogram()
                .register(registry)
                .record(Math.max(0L, durationNanos), TimeUnit.NANOSECONDS);
    }

    /**
     * 统计地址策略的判定结果。
     *
     * @param outcome 判定结果
     */
    public void recordPolicy(String outcome) {
        MeterRegistry registry = registryProvider.getIfAvailable();
        if (registry == null) {
            return;
        }
        Counter.builder("peach.gateway.rate.limit.requests")
                .description("Gateway rate limit decisions")
                .tag("scope", "policy")
                .tag("algorithm", "none")
                .tag("outcome", outcome)
                .register(registry)
                .increment();
    }
}
