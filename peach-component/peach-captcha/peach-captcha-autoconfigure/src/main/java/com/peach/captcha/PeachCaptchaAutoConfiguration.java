package com.peach.captcha;

import com.peach.captcha.factory.CaptchaServiceFactory;
import com.peach.captcha.service.CaptchaCacheService;
import com.peach.captcha.service.CaptchaService;
import com.peach.captcha.service.impl.cache.MemoryCaptchaCacheService;
import com.peach.captcha.service.impl.cache.RedisCaptchaCacheService;
import com.peach.redis.tool.RedisDao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 验证码能力的自动装配。
 * 先按 peach.captcha.cache-type 装配缓存，再用同一个缓存 Bean 装配验证码服务；
 * 业务提供 CaptchaService 或 CaptchaCacheService Bean 即可覆盖默认实现。
 * 设置 peach.captcha.enabled=false 时仍然装配一个拒绝所有请求的实现，
 * 使依赖 CaptchaService 的登录链路保持可启动，并由登录策略决定是否需要验证码。
 * Redis 是可选依赖，因此共享缓存实现放在由 RedisDao 存在性守卫的嵌套配置里。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:41
 */
@Slf4j
@AutoConfiguration
@EnableConfigurationProperties(CaptchaProperties.class)
public class PeachCaptchaAutoConfiguration {

    /**
     * 装配可用的验证码服务；cache-type 与 service-type 在此处决定具体实现。
     *
     * @param properties 验证码配置
     * @param cacheService 当前上下文的缓存实现
     * @return 初始化完成的验证码服务
     */
    @Bean
    @ConditionalOnMissingBean(CaptchaService.class)
    @ConditionalOnProperty(prefix = "peach.captcha", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public CaptchaService captchaService(CaptchaProperties properties, CaptchaCacheService cacheService) {
        log.info("Captcha auto-configuration initialized, type={}, cacheType={}",
                properties.getServiceType(), properties.getCacheType());
        return CaptchaServiceFactory.getCaptchaService(properties, cacheService);
    }

    /**
     * 关闭验证码能力时提供拒绝服务的实现，避免登录链路因缺少 Bean 而启动失败。
     *
     * @param properties 验证码配置
     * @return 对所有请求返回失败的验证码服务
     */
    @Bean
    @ConditionalOnMissingBean(CaptchaService.class)
    @ConditionalOnProperty(prefix = "peach.captcha", name = "enabled", havingValue = "false")
    public CaptchaService disabledCaptchaService(CaptchaProperties properties) {
        log.warn("Captcha capability is disabled by peach.captcha.enabled=false; "
                + "every captcha request will be rejected, serviceType={}", properties.getServiceType());
        return new DisabledCaptchaService();
    }

    /**
     * 装配进程内缓存；条目上限取 memory-cache.max-entries，写满后拒绝新挑战而不清空已有凭证。
     * 关闭验证码能力时仍然装配缓存，使直接注入 CaptchaCacheService 的业务保持可启动。
     *
     * @param properties 验证码配置
     * @return 内存缓存实现
     */
    @Bean
    @ConditionalOnMissingBean(CaptchaCacheService.class)
    @ConditionalOnProperty(prefix = "peach.captcha", name = "cache-type",
            havingValue = "MEMORY", matchIfMissing = true)
    public CaptchaCacheService memoryCaptchaCacheService(CaptchaProperties properties) {
        return new MemoryCaptchaCacheService(properties.getMemoryCache().getMaxEntries());
    }

    /**
     * Redis 共享缓存装配；仅在类路径存在 RedisDao 时生效。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 19:20
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RedisDao.class)
    static class RedisCaptchaCacheConfiguration {

        /**
         * 使用共享 Redis 提供跨实例一致的挑战与回执；缺少 RedisDao 时直接失败，不回退单机内存。
         *
         * @param redisDaoProvider Redis 访问入口
         * @return Redis 缓存实现
         */
        @Bean
        @ConditionalOnMissingBean(CaptchaCacheService.class)
        @ConditionalOnProperty(prefix = "peach.captcha", name = "cache-type", havingValue = "REDIS")
        CaptchaCacheService redisCaptchaCacheService(ObjectProvider<RedisDao> redisDaoProvider) {
            RedisDao redisDao = redisDaoProvider.getIfAvailable();
            if (redisDao == null) {
                throw new IllegalStateException(
                        "peach.captcha.cache-type=REDIS requires a RedisDao bean; "
                                + "add peach-redis-tool-starter or switch to MEMORY");
            }
            return new RedisCaptchaCacheService(redisDao);
        }
    }
}
