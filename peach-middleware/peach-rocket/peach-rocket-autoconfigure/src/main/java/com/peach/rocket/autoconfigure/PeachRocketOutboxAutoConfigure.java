package com.peach.rocket.autoconfigure;

import com.peach.rocket.codec.MqMessageCodec;
import com.peach.rocket.metrics.MqMetrics;
import org.springframework.beans.factory.ObjectProvider;
import com.peach.rocket.context.DefaultMqHeaderResolver;
import com.peach.rocket.outbox.DefaultMqOutboxPublisher;
import com.peach.rocket.outbox.DefaultMqOutboxReplayService;
import com.peach.rocket.outbox.InMemoryMqOutboxStore;
import com.peach.rocket.outbox.MqOutboxDispatcher;
import com.peach.rocket.outbox.MqOutboxPublisher;
import com.peach.rocket.outbox.MqOutboxReplayService;
import com.peach.rocket.outbox.MqOutboxStore;
import com.peach.rocket.route.MqRouteResolver;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.ApplicationContext;
import java.util.concurrent.ExecutorService;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * RocketMQ Outbox 自动装配，生产中可要求持久化 Store 并可复用受管虚拟线程执行器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
@EnableScheduling
@AutoConfiguration
@AutoConfigureAfter(PeachRocketAutoConfigure.class)
@ConditionalOnClass(RocketMQTemplate.class)
@ConditionalOnProperty(prefix = "peach.rocket", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(PeachRocketProperties.class)
@ConditionalOnProperty(prefix = "peach.rocket.outbox", name = "enabled", havingValue = "true")
public class PeachRocketOutboxAutoConfigure {


    /**
     * 选择待发事件的持久化实现。
     *
     * @param properties 组件配置
     * @return 待发存储
     */
    @Bean
    @ConditionalOnMissingBean
    public MqOutboxStore mqOutboxStore(PeachRocketProperties properties) {
        PeachRocketProperties.Outbox outbox = properties.getOutbox();
        return new InMemoryMqOutboxStore(outbox.getInMemoryMaxEntries(),
                outbox.getInMemoryMaxPayloadBytes(), outbox.getInMemoryRetention(), outbox.getInMemoryLease());
    }

    /**
     * 生产环境要求持久化 Outbox 时明确禁止内存实现。
     */
    @Bean
    public SmartInitializingSingleton rocketOutboxDurabilityVerifier(MqOutboxStore outboxStore, PeachRocketProperties properties) {
        return () -> {
            if ((properties.isProduction() || properties.getOutbox().isRequireDurable())
                    && (!outboxStore.isDurable() || !outboxStore.supportsOwnerFencing() || !outboxStore.supportsLeaseRenewal())) {
                throw new IllegalStateException(
                        "peach.rocket.outbox.require-durable requires a persistent MqOutboxStore");
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(MqOutboxStore.class)
    public MqOutboxPublisher mqOutboxPublisher(MqOutboxStore outboxStore,
                                               MqMessageCodec codec,
                                               MqRouteResolver routeResolver,
                                               DefaultMqHeaderResolver headerResolver, PeachRocketProperties properties) {
        return new DefaultMqOutboxPublisher(outboxStore, codec, routeResolver, headerResolver, properties);
    }

    /**
     * 装配待发事件投递调度器。
     *
     * @param outboxStore 待发事件存储
     * @param rocketMQTemplate 消息发送模板
     * @param properties 组件配置
     * @param applicationContext 应用上下文
     * @param metricsProvider 指标实现来源
     * @return 投递调度器
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean({MqOutboxStore.class, RocketMQTemplate.class})
    public MqOutboxDispatcher mqOutboxDispatcher(MqOutboxStore outboxStore,
                                                 RocketMQTemplate rocketMQTemplate,
                                                 PeachRocketProperties properties,
                                                 ApplicationContext applicationContext,
                                                 ObjectProvider<MqMetrics> metricsProvider) {
        ExecutorService executor = null;
        if (properties.getOutbox().isParallelEnabled()) {
            String beanName = properties.getOutbox().getExecutorBeanName();
            Object candidate = applicationContext.getBean(beanName);
            if (!(candidate instanceof ExecutorService managedExecutor)) {
                throw new IllegalStateException("Outbox executor bean must implement ExecutorService: " + beanName);
            }
            executor = managedExecutor;
        }
        return new MqOutboxDispatcher(outboxStore, rocketMQTemplate, properties, executor,
                metricsProvider.getIfAvailable(() -> MqMetrics.NOOP));
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(MqOutboxStore.class)
    public MqOutboxReplayService mqOutboxReplayService(MqOutboxStore outboxStore) {
        return new DefaultMqOutboxReplayService(outboxStore);
    }
}
