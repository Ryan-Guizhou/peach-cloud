package com.peach.email.quickstart.config;

import com.peach.email.quickstart.retry.FixedDelayRetryPolicy;
import com.peach.email.retry.RetryPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 演示覆盖重试策略。
 *
 * <p>幂等存储由自动配置统一提供：存在 RedisDao 时使用 Redis 实现，
 * 否则退回无操作实现。此处不再提供内存实现，避免与生产语义不一致。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "quickstart.email.extensions.enabled", havingValue = "true")
public class EmailExtensionConfiguration {

    /**
     * 固定延迟策略仍服从发送服务对失败分类的约束。
     *
     * @param attempts 最大尝试次数
     * @param delayMillis 固定延迟毫秒
     * @return 自定义重试策略
     */
    @Bean
    public RetryPolicy retryPolicy(@Value("${quickstart.email.extensions.attempts}") int attempts,
                                  @Value("${quickstart.email.extensions.delay-millis}") long delayMillis) {
        return new FixedDelayRetryPolicy(attempts, delayMillis);
    }
}
