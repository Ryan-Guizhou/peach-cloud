package com.peach.gateway.core;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.same.SaSameTemplate;
import com.peach.gateway.core.dao.PeachSaTokenDao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.lang.NonNull;

/**
 * 网关侧 Sa-Token Redis 自动配置。
 *
 * 必须通过 {@code META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports}
 * 注册，并在网关 Lettuce 连接工厂之后、{@code SaBeanInject} 之前加载。不要在组件扫描中重复注册。
 * Sa-Token DAO 复用这条 Lettuce 连接。网关不加载 Jedis 或 Redisson。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/11 14:45
 */
@Slf4j
@AutoConfiguration
@AutoConfigureAfter(name = "com.peach.gateway.core.GatewayRateLimitRedisConfiguration")
@AutoConfigureBefore(name = "cn.dev33.satoken.spring.SaBeanInject")
@ConditionalOnClass({SaTokenDao.class, LettuceConnectionFactory.class})
@ConditionalOnProperty(prefix = "peach.satoken.dao", name = "enabled", havingValue = "true", matchIfMissing = true)
public class GatewaySaTokenAutoConfiguration {

    /**
     * 创建网关侧 Sa-Token DAO。
     *
     * @param connectionFactory 网关唯一的 Lettuce 连接工厂
     * @return Sa-Token DAO 实现
     */
    @Bean
    @ConditionalOnMissingBean(SaTokenDao.class)
    public SaTokenDao saTokenDao(
            @Qualifier(GatewayRateLimitRedisConfiguration.REACTIVE_CONNECTION_FACTORY_BEAN_NAME)
            @NonNull LettuceConnectionFactory connectionFactory) {
        return new PeachSaTokenDao(connectionFactory);
    }

    /**
     * 服务间凭证到期后，由首个写入 Redis 的实例确定新值。显式轮换仍交给框架处理。
     *
     * @param dao 当前应用的凭证存储
     * @return 与已有凭证键和过期策略兼容的服务间认证模板
     */
    @Bean
    @ConditionalOnMissingBean(SaSameTemplate.class)
    public SaSameTemplate peachSameTokenTemplate(SaTokenDao dao) {
        if (!(dao instanceof PeachSaTokenDao redis)) {
            return new SaSameTemplate();
        }
        return new SaSameTemplate() {
            @Override
            public String getToken() {
                String current = getTokenNh();
                if (current != null && !current.isEmpty()) {
                    return current;
                }
                long ttl = SaManager.getConfig().getSameTokenTimeout();
                if (ttl <= 0 && ttl != SaTokenDao.NEVER_EXPIRE) {
                    return super.getToken();
                }
                String candidate = createToken();
                String key = splicingTokenSaveKey();
                var values = redis.stringRedisTemplate.opsForValue();
                Boolean saved = ttl == SaTokenDao.NEVER_EXPIRE
                        ? values.setIfAbsent(key, candidate)
                        : values.setIfAbsent(key, candidate, java.time.Duration.ofSeconds(ttl));
                if (Boolean.TRUE.equals(saved)) {
                    return candidate;
                }
                // 竞争失败后读取胜者，不能将未持久化的候选值发送到下游。
                String winner = getTokenNh();
                if (winner == null || winner.isEmpty()) {
                    throw new IllegalStateException("Shared service credential unavailable");
                }
                return winner;
            }
        };
    }

    /**
     * 在 Sa-Token DAO 初始化完成后立即绑定到 {@link SaManager}。
     *
     * @return Bean 后置处理器
     */
    @Bean
    static SaTokenDaoBindingPostProcessor saTokenDaoBindingPostProcessor() {
        return new SaTokenDaoBindingPostProcessor();
    }

    /**
     * 启动时输出 Sa-Token Redis 绑定信息，便于确认网关未退回内存 DAO。
     *
     * @param saTokenDao Sa-Token DAO 实现
     * @param environment Spring 环境
     * @return 启动校验任务
     */
    @Bean
    ApplicationRunner gatewaySaTokenDaoVerifier(SaTokenDao saTokenDao, Environment environment) {
        return args -> log.info(
                "Gateway Peach Sa-Token DAO active, dao={}, managerDao={}, tokenName={}, redisMode={}, redisHost={}, redisDatabase={}",
                saTokenDao.getClass().getName(),
                SaManager.getSaTokenDao().getClass().getName(),
                SaManager.getConfig().getTokenName(),
                environment.getProperty("peach.redis.mode"),
                environment.getProperty("peach.redis.host"),
                environment.getProperty("peach.redis.database", "0"));
    }

    /**
     * 将 Peach Sa-Token DAO 绑定到全局 {@link SaManager}。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/1 20:02
     */
    static final class SaTokenDaoBindingPostProcessor implements BeanPostProcessor {

        @Override
        public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName) throws BeansException {
            if (bean instanceof PeachSaTokenDao peachSaTokenDao) {
                SaManager.setSaTokenDao(peachSaTokenDao);
                log.info("Gateway Sa-Token DAO bound to SaManager, beanName={}, dao={}",
                        beanName, peachSaTokenDao.getClass().getName());
            }
            return bean;
        }
    }
}
