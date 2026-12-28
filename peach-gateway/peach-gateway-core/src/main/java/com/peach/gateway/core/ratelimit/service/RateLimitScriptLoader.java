package com.peach.gateway.core.ratelimit.service;

import com.peach.gateway.core.ratelimit.script.RateLimitScriptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.cloud.context.scope.refresh.RefreshScopeRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 网关启动及 Nacos 配置刷新时加载限流脚本。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitScriptLoader {

    /**
     * 首次加载所有算法脚本的总等待上限。
     */
    private static final Duration STARTUP_TIMEOUT = Duration.ofSeconds(30);

    private final RateLimitRuleRegistry ruleRegistry;
    private final RateLimitScriptRepository repository;
    private final RateLimitMetrics metrics;

    private final AtomicBoolean reloadRequested = new AtomicBoolean();

    /**
     * 限流关闭时仍更新就绪指标。
     *
     * @return 当前是否需要加载脚本
     */
    public boolean shouldLoadOnStartup() {
        if (!ruleRegistry.getSnapshot().enabled()) {
            metrics.updateScriptReady(repository.isReady());
            return false;
        }
        return true;
    }

    /**
     * 首次加载失败时保留原始异常交给初始化执行器；并发刷新已发布完整快照时沿用该快照。
     *
     * @throws IllegalStateException 新配置取代本次加载且脚本尚未就绪
     */
    public void loadOnStartup() {
        try {
            Boolean published = repository.reload().block(STARTUP_TIMEOUT);
            if (Boolean.TRUE.equals(published)) {
                metrics.recordScriptReload(true);
            } else if (!repository.isReady()) {
                throw new IllegalStateException("Rate limit script snapshot is not ready");
            }
        } catch (RuntimeException exception) {
            metrics.recordScriptReload(false);
            throw exception;
        } finally {
            metrics.updateScriptReady(repository.isReady());
        }
    }

    /**
     * 处理配置环境变化时的脚本更新。
     *
     * @param event 变更事件
     */
    @EventListener(EnvironmentChangeEvent.class)
    public void onEnvironmentChanged(EnvironmentChangeEvent event) {
        boolean reload = event.getKeys().stream().anyMatch(key ->
                key.startsWith("peach.gateway.rate-limit.scripts.")
                        || "peach.gateway.rate-limit.enabled".equals(key));
        if (reload) {
            reloadRequested.set(true);
        }
    }

    /**
     * 配置重新绑定后刷新脚本。
     *
     * @param event 变更事件
     */
    @Order(Ordered.LOWEST_PRECEDENCE)
    @EventListener(RefreshScopeRefreshedEvent.class)
    public void onRefreshScopeRefreshed(RefreshScopeRefreshedEvent event) {
        metrics.updateScriptReady(repository.isReady());
        if (!ruleRegistry.getSnapshot().enabled() || !reloadRequested.getAndSet(false)) {
            return;
        }
        repository.reload()
                .doOnSuccess(published -> {
                    metrics.updateScriptReady(repository.isReady());
                    if (Boolean.TRUE.equals(published)) {
                        metrics.recordScriptReload(true);
                        log.info("Gateway rate limit Lua scripts reloaded");
                    } else {
                        log.warn("Gateway rate limit Lua script reload was superseded by a newer configuration");
                    }
                })
                .doOnError(error -> {
                    metrics.updateScriptReady(repository.isReady());
                    metrics.recordScriptReload(false);
                    log.error("Gateway rate limit Lua script reload failed, errorType={}",
                            rootCause(error).getClass().getSimpleName());
                })
                .subscribe(published -> {
                    // The publish outcome is handled by doOnSuccess above.
                }, error -> {
                    // The failure has been recorded above; consume it to avoid an unhandled reactive error.
                });
    }

    /**
     * 在应用关闭时清除脚本就绪状态，避免关闭阶段继续暴露可用指标。
     */
    @PreDestroy
    public void onShutdown() {
        metrics.updateScriptReady(false);
        log.info("Gateway rate limit Lua script loader stopped");
    }

    /**
     * 沿异常链定位原始加载失败。
     *
     * @param error 失败原因
     * @return 最初的异常
     */
    private Throwable rootCause(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }
}
