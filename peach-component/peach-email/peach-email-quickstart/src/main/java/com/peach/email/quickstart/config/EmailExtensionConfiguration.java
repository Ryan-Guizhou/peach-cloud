package com.peach.email.quickstart.config;

import com.peach.email.idempotency.IdempotencyStore;
import com.peach.email.idempotency.SimpleIdempotencyStore;
import com.peach.email.quickstart.retry.FixedDelayRetryPolicy;
import com.peach.email.retry.RetryPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * 演示覆盖重试和 TTL 存储；复用原子认领实现，避免迁移旧的非原子检查后写入存储。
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

    /**
     * 进程内 TTL 演示；多实例必须提供共享持久化 ClaimingIdempotencyStore。
     *
     * @param retention 认领和发送记录保留时长
     * @param maxEntries 容量上限
     * @return 具备原子认领的有界 TTL 存储
     */
    @Bean
    public IdempotencyStore idempotencyStore(
            @Value("${quickstart.email.extensions.retention}") Duration retention,
            @Value("${quickstart.email.extensions.max-entries}") int maxEntries) {
        return new SimpleIdempotencyStore(retention, maxEntries);
    }
}
