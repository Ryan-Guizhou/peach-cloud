package com.peach.redis.manager;

import com.peach.redis.config.MultiCacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 验证失效通知与在途 Redis 读取竞争时不会恢复已经失效的 L1。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 13:31
 */
class MultiCacheInvalidationRaceTest {

    /**
     * 验证并发失效后旧值不会重新进入一级缓存。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldNotRepopulateL1AfterConcurrentInvalidation() throws InterruptedException {
        RedisTemplate<Object, Object> redis = mock(RedisTemplate.class);
        org.mockito.Mockito.doReturn(org.springframework.data.redis.serializer.RedisSerializer.string())
                .when(redis).getValueSerializer();
        CountDownLatch readStarted = new CountDownLatch(1);
        CountDownLatch releaseRead = new CountDownLatch(1);
        AtomicInteger reads = new AtomicInteger();
        when(redis.execute(org.mockito.ArgumentMatchers.any(org.springframework.data.redis.core.RedisCallback.class))).thenAnswer(invocation -> {
            if (reads.getAndIncrement() == 0) {
                readStarted.countDown();
                if (!releaseRead.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Test Redis read timeout");
                }
                return "5000:\001old-value".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            }
            return null;
        });

        MultiCacheManager manager = new MultiCacheManager(redis, new MultiCacheConfig(), "test", java.util.List.of(), null);
        var cache = manager.getCache("cache");
        AtomicReference<Object> resolved = new AtomicReference<>();
        Thread reader = Thread.ofVirtual().start(() -> resolved.set(cache.get("key", String.class)));
        assertThat(readStarted.await(5, TimeUnit.SECONDS)).isTrue();
        manager.clearAllLocal();
        releaseRead.countDown();
        reader.join(5_000L);

        assertThat(reader.isAlive()).isFalse();
        assertThat(resolved.get()).isNull();
        assertThat(cache.get("key")).isNull();
        assertThat(reads.get()).isEqualTo(2);
    }
}
