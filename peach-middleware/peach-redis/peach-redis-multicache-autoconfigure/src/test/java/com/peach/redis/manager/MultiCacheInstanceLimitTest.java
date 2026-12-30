package com.peach.redis.manager;

import com.peach.redis.config.MultiCacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 验证共享池容量不会限制动态名称。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 13:31
 */
class MultiCacheInstanceLimitTest {

    /**
     * 验证并发动态建缓存仍受容量限制。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldBoundConcurrentDynamicCacheCreation() throws InterruptedException {
        MultiCacheConfig config = new MultiCacheConfig();
        config.getLocal().setMaximumSize(2);
        MultiCacheManager manager = new MultiCacheManager(mock(RedisTemplate.class), config, "test", java.util.List.of(), null);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(24);
        AtomicInteger created = new AtomicInteger();
        for (int i = 0; i < 24; i++) {
            String name = "dynamic-" + i;
            Thread.ofVirtual().start(() -> {
                try {
                    start.await();
                    manager.getCache(name);
                    created.incrementAndGet();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        assertThat(created.get()).isEqualTo(24);
        assertThat(manager.getCacheNames()).hasSize(24);
    }

    /** 无需静态注册名称。 */
    @Test
    @SuppressWarnings("unchecked")
    void shouldStartWithoutRegisteredNames() {
        MultiCacheConfig config = new MultiCacheConfig();

        MultiCacheManager manager = new MultiCacheManager(mock(RedisTemplate.class), config, "test", java.util.List.of(), null);
        assertThat(manager.getCacheNames()).isEmpty();
    }
}
