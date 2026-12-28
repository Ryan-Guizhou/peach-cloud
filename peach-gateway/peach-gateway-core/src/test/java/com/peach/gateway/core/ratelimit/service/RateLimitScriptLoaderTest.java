package com.peach.gateway.core.ratelimit.service;

import com.peach.gateway.core.ratelimit.config.GatewayRateLimitProperties;
import com.peach.gateway.core.ratelimit.script.RateLimitScriptRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.cloud.context.scope.refresh.RefreshScopeRefreshedEvent;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import reactor.core.publisher.Mono;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 限流脚本异步加载生命周期测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/6 00:00
 */
class RateLimitScriptLoaderTest {

    /**
     * 验证快照发布后记录成功指标。
     */
    @Test
    void shouldRecordSuccessfulReloadWhenSnapshotIsPublished() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(false);
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        when(repository.reload()).thenReturn(Mono.just(true));
        when(repository.isReady()).thenReturn(true);

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(RateLimitRuleRegistry.class, () -> registry);
            context.registerBean(RateLimitScriptLoader.class,
                    () -> new RateLimitScriptLoader(registry, repository, metrics));
            context.refresh();

            properties.setEnabled(true);
            context.publishEvent(new EnvironmentChangeEvent(
                    Set.of("peach.gateway.rate-limit.enabled")));
            context.publishEvent(new RefreshScopeRefreshedEvent("rate-limit-script-loader-test"));

            verify(repository).reload();
            verify(metrics, Mockito.times(2)).updateScriptReady(true);
        verify(metrics).recordScriptReload(true);
        }
    }
    /**
     * 验证被替代的重载不计为成功。
     */
    @Test
    void shouldNotRecordSupersededReloadAsSuccessful() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(false);
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        when(repository.reload()).thenReturn(Mono.just(false));
        when(repository.isReady()).thenReturn(false);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(RateLimitRuleRegistry.class, () -> registry);
            context.registerBean(RateLimitScriptLoader.class,
                    () -> new RateLimitScriptLoader(registry, repository, metrics));
            context.refresh();

            properties.setEnabled(true);
            context.publishEvent(new EnvironmentChangeEvent(Set.of("peach.gateway.rate-limit.enabled")));
            context.publishEvent(new RefreshScopeRefreshedEvent("rate-limit-superseded-test"));

            verify(repository).reload();
            verify(metrics, Mockito.times(2)).updateScriptReady(false);
            verify(metrics, never()).recordScriptReload(true);
            verify(metrics, never()).recordScriptReload(false);
        }
    }

    /**
     * 验证首次加载失败时应用仍可启动。
     */
    @Test
    void shouldKeepApplicationStartupWhenInitialScriptLoadFails() throws Exception {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(true);
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        when(repository.reload()).thenReturn(Mono.error(new IllegalStateException("OSS unavailable")));
        when(repository.isReady()).thenReturn(false);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        RateLimitScriptLoader loader = new RateLimitScriptLoader(registry, repository, metrics);

        assertThatCode(() -> loader.run(new DefaultApplicationArguments(new String[0])))
                .doesNotThrowAnyException();

        verify(metrics).updateScriptReady(false);
        verify(metrics).recordScriptReload(false);
    }

    /**
     * 验证启动时禁用限流也注册未就绪指标。
     */
    @Test
    void shouldRegisterNotReadyGaugeWhenRateLimitingIsDisabledAtStartup() throws Exception {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(false);
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        when(repository.isReady()).thenReturn(false);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        RateLimitScriptLoader loader = new RateLimitScriptLoader(registry, repository, metrics);

        loader.run(new DefaultApplicationArguments(new String[0]));

        verify(metrics).updateScriptReady(false);
            verify(repository, never()).reload();
    }

    /**
     * 验证禁用期间仍随配置更新就绪状态。
     */
    @Test
    void shouldRefreshReadinessOnConfigurationChangesWhileDisabled() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(false);
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        when(repository.isReady()).thenReturn(false);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(RateLimitRuleRegistry.class, () -> registry);
            context.registerBean(RateLimitScriptLoader.class,
                    () -> new RateLimitScriptLoader(registry, repository, metrics));
            context.refresh();

            context.publishEvent(new EnvironmentChangeEvent(Set.of(
                    "peach.gateway.rate-limit.scripts.local-location")));
            context.publishEvent(new RefreshScopeRefreshedEvent("rate-limit-disabled-refresh-test"));

            verify(metrics).updateScriptReady(false);
            verify(repository, never()).reload();
        }
    }

    /**
     * 验证失败计数增加且保留原就绪状态。
     */
    @Test
    void shouldRecordFailedReloadAndPreservePreviousReadiness() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        properties.setEnabled(false);
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        when(repository.reload()).thenReturn(Mono.error(new IllegalStateException("invalid script")));
        when(repository.isReady()).thenReturn(true);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(RateLimitRuleRegistry.class, () -> registry);
            context.registerBean(RateLimitScriptLoader.class,
                    () -> new RateLimitScriptLoader(registry, repository, metrics));
            context.refresh();

            properties.setEnabled(true);
            context.publishEvent(new EnvironmentChangeEvent(Set.of("peach.gateway.rate-limit.enabled")));
            context.publishEvent(new RefreshScopeRefreshedEvent("rate-limit-script-failure-test"));

            verify(repository).reload();
            verify(metrics, Mockito.times(2)).updateScriptReady(true);
            verify(metrics).recordScriptReload(false);
        }
    }

    /**
     * 验证应用退出时清除脚本就绪标记。
     */
    @Test
    void shouldClearScriptReadinessWhenApplicationShutsDown() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = mock(RateLimitScriptRepository.class);
        RateLimitMetrics metrics = mock(RateLimitMetrics.class);
        RateLimitScriptLoader loader = new RateLimitScriptLoader(registry, repository, metrics);

        loader.onShutdown();

        verify(metrics).updateScriptReady(false);
    }


}
