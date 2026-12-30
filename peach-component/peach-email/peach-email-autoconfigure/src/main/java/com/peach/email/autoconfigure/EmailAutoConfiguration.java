package com.peach.email.autoconfigure;

import com.peach.email.constant.EmailConstant;
import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailTransport;
import com.peach.email.idempotency.IdempotencyStore;
import com.peach.email.idempotency.NoOpIdempotencyStore;
import com.peach.email.idempotency.RedisIdempotencyStore;
import com.peach.email.retry.RetryPolicy;
import com.peach.email.retry.SimpleRetryPolicy;
import com.peach.email.router.ProviderRouter;
import com.peach.email.schedule.InMemoryMailScheduler;
import com.peach.email.schedule.MailScheduler;
import com.peach.email.service.MailClient;
import com.peach.email.template.FreeMarkerTemplateRenderer;
import com.peach.email.template.TemplateManager;
import com.peach.email.template.TemplateRenderer;
import com.peach.email.template.TemplateResolver;
import com.peach.redis.tool.RedisDao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

/**
 * 邮件发送能力的自动装配。
 *
 * <p>提供商元数据由 {@link EmailProviderRegistrar} 统一解析，只有具备完整凭据的条目会注册为发送候选；
 * 缺少配置不会阻塞应用启动，发送时返回明确的永久失败。</p>
 *
 * <p>业务可通过提供 {@link EmailTransport} Bean 扩展自定义传输实现，这些实现会在内置 SMTP 提供商
 * 注册后按同名覆盖，用于接入云厂商 API 直发等非 SMTP 通道。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:16
 */
@Slf4j
@AutoConfiguration
@EnableConfigurationProperties(EmailProperties.class)
public class EmailAutoConfiguration {

    /**
     * 解析提供商配置并装配投递路由。
     *
     * @param properties 配置属性
     * @param customTransports 业务提供的自定义传输实现
     * @return 提供者路由器
     */
    @Bean
    @ConditionalOnMissingBean(ProviderRouter.class)
    public ProviderRouter providerRouter(EmailProperties properties,
                                         ObjectProvider<EmailTransport> customTransports) {
        ProviderRouter router = new ProviderRouter();
        EmailProviderRegistrar.register(router, properties);
        registerCustomTransports(router, properties, customTransports);
        return router;
    }

    @Bean
    @ConditionalOnMissingBean(MailClient.class)
    public MailClient mailClient(ProviderRouter router,
                                 IdempotencyStore idempotencyStore,
                                 RetryPolicy retryPolicy,
                                 EmailProperties properties,
                                 ObjectProvider<MailScheduler> schedulerProvider) {
        return new MailClient(router, idempotencyStore, retryPolicy,
                properties.getDefaultProvider(), schedulerProvider.getIfAvailable());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean(MailScheduler.class)
    @ConditionalOnProperty(prefix = "peach.email.schedule", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public MailScheduler mailScheduler(EmailProperties properties) {
        return new InMemoryMailScheduler();
    }


    /**
     * 装配无操作幂等存储作为兜底，保证未提供 Redis 时应用仍可启动。
     *
     * <p>该兜底不具备去重能力，会记录告警。生产环境应提供 {@code RedisDao}
     * 以启用 {@link RedisIdempotencyStore}，或自行提供 {@link IdempotencyStore} 实现。</p>
     *
     * @return 无操作幂等存储
     */
    @Bean
    @ConditionalOnMissingBean(IdempotencyStore.class)
    public IdempotencyStore idempotencyStore() {
        log.warn("No IdempotencyStore available, falling back to no-op; "
                + "concurrent sends with the same key may deliver duplicates. "
                + "Provide RedisDao or a custom IdempotencyStore bean for production");
        return new NoOpIdempotencyStore();
    }

    /**
     * Redis 类与 Bean 同时存在时装配跨实例幂等存储。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:30
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RedisDao.class)
    static class RedisIdempotencyConfiguration {

        /**
         * 使用共享 Redis 提供跨实例原子认领。
         *
         * @param redis Redis 访问入口
         * @param properties 组件配置
         * @return 跨实例幂等存储
         */
        @Bean
        @ConditionalOnBean(RedisDao.class)
        IdempotencyStore redisIdempotencyStore(RedisDao redis, EmailProperties properties) {
            return new RedisIdempotencyStore(redis,
                    properties.getIdempotency().getRetention());
        }
    }

    @Bean
    @ConditionalOnMissingBean(RetryPolicy.class)
    public RetryPolicy retryPolicy(EmailProperties properties) {
        EmailProperties.Retry retry = properties.getRetry();
        int maxAttempts = retry == null || retry.getMaxAttempts() == null
                ? EmailConstant.DEFAULT_MAX_ATTEMPTS
                : retry.getMaxAttempts();
        long baseDelayMillis = retry == null || retry.getBaseDelayMillis() == null
                ? EmailConstant.DEFAULT_BASE_DELAY_MILLIS
                : retry.getBaseDelayMillis();
        return new SimpleRetryPolicy(maxAttempts, baseDelayMillis);
    }

    @Bean
    @ConditionalOnMissingBean(TemplateRenderer.class)
    public TemplateRenderer templateRenderer() {
        return new FreeMarkerTemplateRenderer();
    }

    @Bean
    @ConditionalOnMissingBean(TemplateManager.class)
    public TemplateManager templateManager(TemplateRenderer templateRenderer,
                                           ObjectProvider<List<TemplateResolver>> resolversProvider) {
        List<TemplateResolver> resolvers = resolversProvider.getIfAvailable();
        return new TemplateManager(templateRenderer, resolvers);
    }

    /**
     * 注册业务自定义传输实现。
     *
     * <p>自定义传输必须能按名称匹配到已配置的提供商，才能获得主机与凭据；
     * 未匹配到配置的实现不会被注册，避免无上下文的传输参与路由。</p>
     *
     * @param router 提供者路由器
     * @param properties 配置属性
     * @param customTransports 业务提供的传输实现
     */
    private void registerCustomTransports(ProviderRouter router, EmailProperties properties,
                                          ObjectProvider<EmailTransport> customTransports) {
        Map<String, EmailProperties.Provider> providers = properties.getProviders();
        if (providers == null || providers.isEmpty()) {
            return;
        }
        customTransports.orderedStream().forEach(transport -> {
            String name = transport.getName();
            EmailProperties.Provider provider = providers.get(name);
            if (provider == null) {
                log.warn("Custom email transport has no matching provider configuration, transport={}, skipped", name);
                return;
            }
            EmailContext context = EmailProviderRegistrar.buildContext(name, provider);
            router.register(name, transport, context, provider.getPriority());
        });
    }
}
