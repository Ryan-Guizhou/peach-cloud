package com.peach.gateway.core.ratelimit.service;

import com.peach.common.constant.ServicePathConstant;
import com.peach.gateway.core.ratelimit.config.GatewayRateLimitProperties;
import com.peach.gateway.core.ratelimit.model.RateLimitAlgorithm;
import com.peach.gateway.core.ratelimit.model.RateLimitConfigurationSnapshot;
import com.peach.gateway.core.ratelimit.model.RateLimitRule;
import com.peach.gateway.core.ratelimit.model.RateLimitScriptConfiguration;
import com.peach.gateway.core.ratelimit.script.RateLimitRemoteScriptAddressValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.context.scope.refresh.RefreshScopeRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 限流规则注册表。配置刷新采用不可变快照原子替换。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Slf4j
@Component
public class RateLimitRuleRegistry {

    /**
     * 限流规则可配置的最大突发容量。
     */
    private static final int MAX_BURST_CAPACITY = 1_000_000;

    /**
     * 滑动日志允许的请求数上限。
     */
    private static final int MAX_SLIDING_LOG_LIMIT = 1_000;

    /**
     * 滑动日志规则的单次成本上限。
     */
    private static final int MAX_SLIDING_LOG_COST = 100;

    /**
     * 单个请求可同时匹配的规则数。
     */
    private static final int MAX_MATCHED_RULES_PER_REQUEST = 64;

    /**
     * 限流时间窗口上限（毫秒）。
     */
    private static final long MAX_WINDOW_MILLIS = Duration.ofDays(365).toMillis();

    /**
     * 单次加载允许的规则总数。
     */
    private static final int MAX_RULE_COUNT = 500;

    private final GatewayRateLimitProperties properties;

    private final AtomicReference<RateLimitConfigurationSnapshot> snapshot =
            new AtomicReference<>(RateLimitConfigurationSnapshot.empty());

    public RateLimitRuleRegistry(GatewayRateLimitProperties properties) {
        this.properties = properties;
        refresh();
    }

    public List<RateLimitRule> getRules() {
        return snapshot.get().rules();
    }

    public RateLimitConfigurationSnapshot getSnapshot() {
        return snapshot.get();
    }

    /**
     * 在配置作用域刷新后重建规则快照。
     *
     * @param event 变更事件
     */
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener(RefreshScopeRefreshedEvent.class)
    public void onRefreshScopeRefreshed(RefreshScopeRefreshedEvent event) {
        try {
            refresh();
            log.info("Gateway rate limit configuration refreshed, ruleCount={}", snapshot.get().rules().size());
        } catch (RuntimeException exception) {
            log.error("Gateway rate limit configuration refresh rejected, reason={}",
                    exception.getClass().getSimpleName());
        }
    }

    /**
     * 校验全部规则和策略列表后一次性替换当前快照。
     */
    public synchronized void refresh() {
        List<GatewayRateLimitProperties.RuleProperties> configured = properties.getRules();
        if (configured == null) {
            configured = List.of();
        }
        if (configured.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Rate limit rules must not contain null entries");
        }
        List<GatewayRateLimitProperties.RuleProperties> enabledRules = configured.stream()
                .filter(GatewayRateLimitProperties.RuleProperties::isEnabled)
                .toList();
        if (properties.getFailureMode() == null) {
            throw new IllegalArgumentException("Rate limit failure-mode must be configured");
        }
        int maxMatchedRules = properties.getMaxMatchedRulesPerRequest();
        if (maxMatchedRules < 1 || maxMatchedRules > MAX_MATCHED_RULES_PER_REQUEST) {
            throw new IllegalArgumentException("max-matched-rules-per-request must be between 1 and "
                    + MAX_MATCHED_RULES_PER_REQUEST);
        }
        if (properties.getMaxRules() < 1 || properties.getMaxRules() > MAX_RULE_COUNT) {
            throw new IllegalArgumentException("max-rules must be between 1 and " + MAX_RULE_COUNT);
        }
        if (enabledRules.size() > properties.getMaxRules()) {
            throw new IllegalArgumentException("Enabled rate limit rule count exceeds configured maximum");
        }
        if (properties.getFailureMode() == null) {
            throw new IllegalArgumentException("Rate limit failure-mode is required");
        }
        List<String> trustedProxies = TrustedProxyClientIpResolver.normalizeNetworks(
                properties.getTrustedProxies());

        Set<String> ruleIds = new LinkedHashSet<>();
        List<RateLimitRule> rules = enabledRules.stream()
                .map(source -> {
                    RateLimitRule rule = toRule(source);
                    if (!ruleIds.add(rule.id())) {
                        throw new IllegalArgumentException("Duplicate rate limit rule id: " + rule.id());
                    }
                    return rule;
                })
                .sorted(Comparator.comparingInt(RateLimitRule::priority))
                .toList();

        RateLimitConfigurationSnapshot previous = snapshot.get();
        RateLimitScriptConfiguration scriptConfiguration =
                RateLimitScriptConfiguration.from(properties.getScripts());
        RateLimitRemoteScriptAddressValidator.validateConfiguration(scriptConfiguration);
        RateLimitConfigurationSnapshot replacement = new RateLimitConfigurationSnapshot(
                previous.generation() + 1,
                properties.isEnabled(),
                properties.getFailureMode(),
                maxMatchedRules,
                trustedProxies,
                scriptConfiguration,
                rules,
                normalizeIpValues(properties.getAllowlistIps()),
                normalizeIpValues(properties.getDenylistIps()));
        snapshot.set(replacement);
        warnBroadOverlap(rules);
    }

    /**
     * 将绑定属性转换为运行期规则。
     *
     * @param source 数据来源
     * @return 生效的限流规则
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private RateLimitRule toRule(GatewayRateLimitProperties.RuleProperties source) {
        String id = source.getId() == null ? "" : source.getId().trim();
        if (!id.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")
                || source.getScope() == null || source.getAlgorithm() == null) {
            throw new IllegalArgumentException("Rate limit rule id, scope and algorithm are required and valid");
        }

        int cost = source.getCost();
        if (cost <= 0) {
            throw new IllegalArgumentException("Rate limit rule cost must be positive: " + id);
        }

        int limit = source.getLimit();
        int burstCapacity = source.getBurstCapacity();
        long windowMs = requiresWindow(source.getAlgorithm())
                ? resolveWindowMillis(source.getWindow(), id) : 0L;
        double replenishRate = source.getReplenishRate();
        double leakRate = source.getLeakRate();

        switch (source.getAlgorithm()) {
            case SLIDING_WINDOW_LOG -> {
                if (limit <= 0 || limit > MAX_SLIDING_LOG_LIMIT
                        || cost > MAX_SLIDING_LOG_COST || cost > limit) {
                    throw new IllegalArgumentException(
                            "Sliding window log limit must be 1.." + MAX_SLIDING_LOG_LIMIT
                                    + " and cost must be 1.." + MAX_SLIDING_LOG_COST + ": " + id);
                }
            }
            case FIXED_WINDOW, SLIDING_WINDOW_COUNTER -> {
                if (limit <= 0 || limit > MAX_BURST_CAPACITY || cost > limit) {
                    throw new IllegalArgumentException("Window limit must be within supported range and >= cost: " + id);
                }
            }
            case TOKEN_BUCKET, GCRA -> validateRateAndCapacity(replenishRate, burstCapacity, cost, id);
            case LEAKY_BUCKET -> validateRateAndCapacity(leakRate, burstCapacity, cost, id);
        }

        List<String> paths = normalizePaths(source.getPaths(), id);
        Set<String> methods = normalizeMethods(source.getMethods());
        Set<String> routeIds = normalizeValues(source.getRouteIds());

        return new RateLimitRule(id, source.isEnabled(), source.getScope(), source.getAlgorithm(),
                source.getPriority(), methods, paths, routeIds, limit, windowMs,
                replenishRate, burstCapacity, leakRate, cost);
    }

    /**
     * 提示宽泛路径规则可能产生的重叠。
     *
     * @param rules 规则集合
     */
    private void warnBroadOverlap(List<RateLimitRule> rules) {
        long broadRules = rules.stream().filter(this::isBroadRule).count();
        if (broadRules > 1) {
            log.warn("Gateway rate limit has {} broad rules; a single request may match several of them",
                    broadRules);
        }
    }

    private boolean isBroadRule(RateLimitRule rule) {
        return rule.paths().isEmpty()
                || rule.paths().stream().anyMatch(path -> ServicePathConstant.ALL_PATHS.equals(path) || path.endsWith(ServicePathConstant.ALL_PATHS));
    }

    /**
     * 判断当前算法是否要求时间窗口。
     *
     * @param algorithm 算法名称
     * @return 算法是否依赖时间窗口
     */
    private boolean requiresWindow(RateLimitAlgorithm algorithm) {
        return algorithm == RateLimitAlgorithm.FIXED_WINDOW
                || algorithm == RateLimitAlgorithm.SLIDING_WINDOW_LOG
                || algorithm == RateLimitAlgorithm.SLIDING_WINDOW_COUNTER;
    }

    /**
     * 取得并校验毫秒级窗口。
     *
     * @param window 时间窗口
     * @param ruleId 规则标识
     * @return 窗口毫秒数
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private long resolveWindowMillis(Duration window, String ruleId) {
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("Rate limit window must be positive: " + ruleId);
        }
        long millis = window.toMillis();
        if (millis <= 0 || millis > MAX_WINDOW_MILLIS) {
            throw new IllegalArgumentException("Rate limit window is outside supported range: " + ruleId);
        }
        return millis;
    }

    /**
     * 检查速率与容量能否支持单次请求成本。
     *
     * @param rate 允许速率
     * @param capacity 容量上限
     * @param cost 请求成本
     * @param ruleId 规则标识
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void validateRateAndCapacity(double rate, int capacity, int cost, String ruleId) {
        if (!Double.isFinite(rate) || rate <= 0 || rate > 1_000_000_000D
                || capacity <= 0 || capacity > MAX_BURST_CAPACITY || cost > capacity) {
            throw new IllegalArgumentException("Invalid rate, capacity or cost for rule: " + ruleId);
        }
    }

    /**
     * 规范化规则选择的路径集合。
     *
     * @param configured 配置值
     * @param ruleId 规则标识
     * @return 路径选择列表
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private List<String> normalizePaths(List<String> configured, String ruleId) {
        if (configured == null) {
            return List.of();
        }
        List<String> paths = new ArrayList<>();
        for (String path : configured) {
            if (path == null || !path.trim().startsWith("/") || path.contains("?")) {
                throw new IllegalArgumentException("Invalid URI pattern in rate limit rule: " + ruleId);
            }
            paths.add(path.trim());
        }
        return List.copyOf(paths);
    }

    /**
     * 统一请求方法的比较形式。
     *
     * @param configured 配置值
     * @return 方法集合
     */
    private Set<String> normalizeMethods(List<String> configured) {
        if (configured == null) {
            return Set.of();
        }
        return configured.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * 规范化地址策略中的 IP 值。
     *
     * @param configured 配置值
     * @return 地址策略集合
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private Set<String> normalizeIpValues(List<String> configured) {
        if (configured == null) {
            return Set.of();
        }
        return configured.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> {
                    String normalized = TrustedProxyClientIpResolver.canonicalizeAddress(value);
                    if (normalized == null) {
                        throw new IllegalArgumentException("Invalid IP address in rate limit policy");
                    }
                    return normalized;
                })
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * 整理规则选择器的候选值。
     *
     * @param configured 配置值
     * @return 去重后的候选项
     */
    private Set<String> normalizeValues(List<String> configured) {
        if (configured == null) {
            return Set.of();
        }
        return configured.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .collect(Collectors.toUnmodifiableSet());
    }
}
