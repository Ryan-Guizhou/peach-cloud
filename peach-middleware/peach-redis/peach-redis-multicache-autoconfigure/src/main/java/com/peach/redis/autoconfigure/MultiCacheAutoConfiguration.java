package com.peach.redis.autoconfigure;


import com.peach.redis.listener.CacheMessageListener;
import com.peach.redis.constant.MultiCacheConstant;
import com.peach.redis.config.MultiCacheConfig;
import com.peach.redis.manager.MultiCacheManager;
import com.peach.redis.manager.CacheInvalidations;
import com.peach.redis.spi.CachePolicyProvider;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import java.time.Duration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.util.Objects;


/**
 * 多级缓存自动注入。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/4 17:29
 */
@Slf4j
@AutoConfiguration
@AutoConfigureAfter(name = {"com.peach.redis.autoconfigure.PeachRedisAutoConfiguration",
        "org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration",
        "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration"})
@EnableConfigurationProperties(MultiCacheConfig.class)
@ConditionalOnProperty(prefix = "peach.multicache", name = "enabled", matchIfMissing = true)
public class MultiCacheAutoConfiguration<K, V>{

    @Bean
    @DependsOn("redisTemplate")
    @ConditionalOnMissingBean(MultiCacheManager.class)
    public MultiCacheManager cacheManager(RedisTemplate<K, V> redisTemplate, MultiCacheConfig cacheConfig,
                                          Environment environment, ObjectProvider<CachePolicyProvider> providers,
                                          ObjectProvider<CacheInvalidations> events) {
        return new MultiCacheManager(redisTemplate, cacheConfig, environment.getProperty("spring.application.name", "local"),
                providers.orderedStream().toList(), events.getIfAvailable());
    }

    @Bean
    @ConditionalOnBean({JdbcTemplate.class, PlatformTransactionManager.class})
    @ConditionalOnMissingBean
    public CacheInvalidations cacheInvalidations(JdbcTemplate jdbc) {
        return new CacheInvalidations(jdbc);
    }

    @Bean
    @org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization
    @ConditionalOnBean(CacheInvalidations.class)
    public org.springframework.beans.factory.DisposableBean cacheRetryWorker(MultiCacheManager manager) {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setThreadNamePrefix("cache-invalidation-");
        scheduler.initialize();
        scheduler.scheduleWithFixedDelay(manager::retryPending, Duration.ofSeconds(1));
        return scheduler::shutdown;
    }

    /**
     * 注册节点间缓存失效监听容器。
     *
     * @param cacheConfig 缓存策略
     * @param redisTemplate Redis操作模板
     * @param cacheManager 缓存管理器
     * @return 缓存通知监听容器
     */
    @Bean
    @DependsOn("redisTemplate")
    @ConditionalOnMissingBean(name = "cacheListenerContainer")
    public RedisMessageListenerContainer cacheListenerContainer(MultiCacheConfig cacheConfig, RedisTemplate<K, V> redisTemplate, MultiCacheManager cacheManager) {
        log.info("init RedisMessageListenerContainer successful");
        RedisMessageListenerContainer cacheListenerContainer = new RedisMessageListenerContainer();
        cacheListenerContainer.setConnectionFactory(Objects.requireNonNull(redisTemplate.getConnectionFactory()));
        CacheMessageListener cacheMessageListener = new CacheMessageListener(cacheManager);
        cacheListenerContainer.addMessageListener(cacheMessageListener, new ChannelTopic(MultiCacheConstant.CACHE_MESSAGE_TOPIC));
        return cacheListenerContainer;
    }

}
