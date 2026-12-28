package com.peach.satoken.autoconfigure;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.same.SaSameTemplate;
import com.peach.satoken.dao.PeachSaTokenDao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.lang.NonNull;

/**
 * Sa-Token DAO 自动配置。
 *
 * 当项目中存在 Redis 连接工厂且开启 `peach.satoken.dao.enabled` 时，注册基于 Redis 的 `SaTokenDao` 实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Slf4j
@AutoConfiguration
@AutoConfigureAfter(name = "com.peach.redis.autoconfigure.PeachRedisAutoConfiguration")
@ConditionalOnClass({SaTokenDao.class, RedisConnectionFactory.class})
@ConditionalOnProperty(prefix = "peach.satoken.dao", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PeachSaTokenDaoAutoConfiguration {

    /**
     * 创建 Sa-Token DAO。
     *
     * @param redisConnectionFactory Redis 连接工厂
     * @return Sa-Token DAO 实现
     */
    @Bean
    @ConditionalOnBean(RedisConnectionFactory.class)
    @ConditionalOnMissingBean(SaTokenDao.class)
    public SaTokenDao saTokenDao(@NonNull RedisConnectionFactory redisConnectionFactory,
                                 @Value("${peach.satoken.dao.search-max-matches:50000}") int maxMatches) {
        return new PeachSaTokenDao(redisConnectionFactory, maxMatches);
    }

    /**
     * 服务间凭证到期后，由首个写入 Redis 的实例确定新值。显式轮换仍交给框架处理。
     *
     * @param dao 当前应用的凭证存储
     * @return 与已有凭证键和过期策略兼容的服务间认证模板
     */
    @Bean
    @ConditionalOnBean(SaTokenDao.class)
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
     * Verify Sa-Token Redis persistence at startup.
     *
     * @param saTokenDao Sa-Token DAO implementation
     * @param environment Spring environment
     * @return startup verifier
     */
    @Bean
    @ConditionalOnBean(SaTokenDao.class)
    public ApplicationRunner peachSaTokenDaoVerifier(SaTokenDao saTokenDao, Environment environment) {
        return args -> log.info("Peach Sa-Token DAO active, dao={}, tokenName={}, redisMode={}, redisHost={}, redisDatabase={}",
                saTokenDao.getClass().getName(),
                SaManager.getConfig().getTokenName(),
                environment.getProperty("peach.redis.mode"),
                environment.getProperty("peach.redis.host"),
                environment.getProperty("peach.redis.database", "0"));
    }
}
