package com.peach.email.quickstart.config;

import com.peach.email.core.SendResult;
import com.peach.email.idempotency.IdempotencyStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 测试专用幂等存储，使幂等能力在无 Redis 的测试环境仍可验证。
 *
 * <p>自动配置在缺少 Redis 时退回无操作实现，不具备去重能力；
 * 本配置位于 src/test，仅用于让能力测试断言真实幂等语义，
 * 不参与生产装配，也不代表生产可以省略 Redis。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:30
 */
@Configuration(proxyBeanMethods = false)
public class TestIdempotencyConfiguration {

    /**
     * 提供单 JVM 内具备原子认领的幂等存储。
     *
     * @return 测试用幂等存储
     */
    @Bean
    @ConditionalOnMissingBean(IdempotencyStore.class)
    public IdempotencyStore testIdempotencyStore() {
        return new InMemoryIdempotencyStore();
    }

    /**
     * 最小内存幂等实现，仅保证单 JVM 内同键互斥。
     */
    private static final class InMemoryIdempotencyStore implements IdempotencyStore {

        private final ConcurrentMap<String, String> claims = new ConcurrentHashMap<>();

        private final ConcurrentMap<String, SendResult> sent = new ConcurrentHashMap<>();

        @Override
        public boolean exists(String key) {
            return sent.containsKey(key);
        }

        @Override
        public String tryClaim(String key) {
            if (sent.containsKey(key)) {
                return null;
            }
            String token = UUID.randomUUID().toString();
            return claims.putIfAbsent(key, token) == null ? token : null;
        }

        @Override
        public void markSent(String key, String claimToken, SendResult result) {
            sent.put(key, result);
            claims.remove(key, claimToken);
        }

        @Override
        public void markUnknown(String key, String claimToken) {
            claims.remove(key, claimToken);
        }

        @Override
        public void releaseClaim(String key, String claimToken) {
            claims.remove(key, claimToken);
        }
    }
}
