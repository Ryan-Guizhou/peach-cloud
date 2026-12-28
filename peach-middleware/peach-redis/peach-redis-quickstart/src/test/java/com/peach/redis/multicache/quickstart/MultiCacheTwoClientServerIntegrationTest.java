package com.peach.redis.multicache.quickstart;

import com.peach.redis.config.MultiCacheConfig;
import com.peach.redis.listener.CacheMessageListener;
import com.peach.redis.manager.MultiCache;
import com.peach.redis.manager.MultiCacheManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.cache.Cache;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 两个独立 Jedis 连接与本地缓存验证 Pub/Sub 失效及 L2 读取。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
@EnabledIfEnvironmentVariable(named = "RUN_REDIS_CLIENT_IT", matches = "true")
class MultiCacheTwoClientServerIntegrationTest {

    /**
     * 验证其他节点更新后本地失效且重新读取新值。
     */
    @Test
    void peerUpdateInvalidatesLocalL1AndNextReadFindsNewValue() throws Exception {
        JedisConnectionFactory firstFactory = factory();
        JedisConnectionFactory secondFactory = factory();
        RedisMessageListenerContainer listener = null;
        String prefix = "twoclient:cache:" + UUID.randomUUID();
        String key = "SKU-777";
        String redisKey = prefix + ":products:" + key;
        StringRedisTemplate firstRedis = new StringRedisTemplate(firstFactory);
        firstRedis.afterPropertiesSet();
        StringRedisTemplate secondRedis = new StringRedisTemplate(secondFactory);
        secondRedis.afterPropertiesSet();

        try {
            MultiCacheConfig config = new MultiCacheConfig();
            config.setCacheNames(Set.of("products"));
            config.setCachePrefix(prefix);
            config.getRedis().setTopic(prefix + ":invalidations");
            MultiCacheManager first = new MultiCacheManager(firstRedis, config);
            MultiCacheManager second = new MultiCacheManager(secondRedis, config);
            Cache writer = first.getCache("products");
            Cache reader = second.getCache("products");

            listener = new RedisMessageListenerContainer();
            listener.setConnectionFactory(secondFactory);
            listener.addMessageListener(new CacheMessageListener(second),
                    new ChannelTopic(config.getRedis().getTopic()));
            listener.afterPropertiesSet();
            listener.start();

            writer.put(key, "before");
            // Wait until the first publication is processed before priming the remote L1.
            Thread.sleep(300);
            assertThat(reader.get(key)).isNotNull();
            assertThat(reader.get(key).get()).isEqualTo("before");
            assertThat(((MultiCache) reader).getLocalCache().getIfPresent(key)).isEqualTo("before");

            writer.put(key, "after");
            boolean invalidated = false;
            for (int attempt = 0; attempt < 100; attempt++) {
                if (((MultiCache) reader).getLocalCache().getIfPresent(key) == null) {
                    invalidated = true;
                    break;
                }
                Thread.sleep(50);
            }
            assertThat(invalidated).as("Remote Pub/Sub listener should invalidate L1").isTrue();
            assertThat(reader.get(key).get()).isEqualTo("after");
            // 此 Manager 未运行在 Hutool SpringUtil 静态上下文中，也必须能清理。
            writer.clear();
            assertThat(writer.get(key)).isNull();
            boolean clearReceived = false;
            for (int attempt = 0; attempt < 100; attempt++) {
                if (((MultiCache) reader).getLocalCache().getIfPresent(key) == null) {
                    clearReceived = true;
                    break;
                }
                Thread.sleep(50);
            }
            assertThat(clearReceived).as("Remote clear notification should invalidate L1").isTrue();
            assertThat(reader.get(key)).isNull();
            assertThat(Boolean.TRUE.equals(firstRedis.hasKey(redisKey))).isFalse();
        } finally {
            firstRedis.delete(redisKey);
            if (listener != null) {
                listener.stop();
                listener.destroy();
            }
            secondFactory.destroy();
            firstFactory.destroy();
        }
    }

    /**
     * 验证重新订阅清除漏收通知的本地副本。
     */
    @Test
    void resubscriptionClearsL1ValuesThatMissedPubSubMessages() throws Exception {
        JedisConnectionFactory publisherFactory = factory();
        JedisConnectionFactory receiverFactory = factory();
        String prefix = "twoclient:resubscribe:" + UUID.randomUUID();
        String cacheName = "products";
        String key = "SKU-909";
        String redisKey = prefix + ":" + cacheName + ":" + key;
        StringRedisTemplate publisher = new StringRedisTemplate(publisherFactory);
        publisher.afterPropertiesSet();
        StringRedisTemplate receiver = new StringRedisTemplate(receiverFactory);
        receiver.afterPropertiesSet();
        RedisMessageListenerContainer listener = null;

        try {
            MultiCacheConfig config = new MultiCacheConfig();
            config.setCacheNames(Set.of(cacheName));
            config.setCachePrefix(prefix);
            config.getRedis().setTopic(prefix + ":invalidations");
            MultiCacheManager writerManager = new MultiCacheManager(publisher, config);
            MultiCacheManager readerManager = new MultiCacheManager(receiver, config);
            Cache writer = writerManager.getCache(cacheName);
            Cache reader = readerManager.getCache(cacheName);

            listener = new RedisMessageListenerContainer();
            listener.setConnectionFactory(receiverFactory);
            CountDownLatch subscriptionReady = new CountDownLatch(1);
            CountDownLatch initialInvalidationReceived = new CountDownLatch(1);
            listener.addMessageListener(new CacheMessageListener(readerManager) {
                @Override
                public void onChannelSubscribed(byte[] channel, long count) {
                    super.onChannelSubscribed(channel, count);
                    subscriptionReady.countDown();
                }

                @Override
                public void onMessage(Message message, byte[] pattern) {
                    super.onMessage(message, pattern);
                    initialInvalidationReceived.countDown();
                }
            }, new ChannelTopic(config.getRedis().getTopic()));
            listener.afterPropertiesSet();
            listener.start();
            // 等待首次订阅确认并完成 L1 清理，避免异步 ACK 清空刚刚回填的测试值。
            assertThat(subscriptionReady.await(5, TimeUnit.SECONDS)).isTrue();

            writer.put(key, "initial");
            // 先消费写入通知，再回填 L1，避免旧通知延迟清空新缓存导致断言竞态。
            assertThat(initialInvalidationReceived.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(reader.get(key).get()).isEqualTo("initial");
            assertThat(((MultiCache) reader).getLocalCache().getIfPresent(key)).isEqualTo("initial");

            // Stop the subscription, not the Redis data connection: published changes are lost.
            listener.stop();
            writer.put(key, "fresh");
            assertThat(reader.get(key).get()).as("Disconnected receiver still has stale L1").isEqualTo("initial");

            // Spring Data Redis SubscriptionListener clears all local L1 on subscription ACK.
            listener.start();
            boolean cleared = false;
            for (int attempt = 0; attempt < 60; attempt++) {
                if (((MultiCache) reader).getLocalCache().getIfPresent(key) == null) {
                    cleared = true;
                    break;
                }
                Thread.sleep(50);
            }
            assertThat(cleared).as("Re-established subscription must drop missed L1 values").isTrue();
            assertThat(reader.get(key).get()).isEqualTo("fresh");
        } finally {
            publisher.delete(redisKey);
            if (listener != null) {
                listener.stop();
                listener.destroy();
            }
            receiverFactory.destroy();
            publisherFactory.destroy();
        }
    }

    /**
     * 验证本地写入不会超过较短的远端有效期。
     */
    @Test
    void localWriteCannotOutliveShortRedisTtl() throws Exception {
        JedisConnectionFactory connectionFactory = factory();
        String prefix = "twoclient:pttl:write:" + UUID.randomUUID();
        String key = "SKU-ttl";
        String redisKey = prefix + ":products:" + key;
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.afterPropertiesSet();

        try {
            MultiCacheConfig config = new MultiCacheConfig();
            config.setCachePrefix(prefix);
            config.getRedis().setDefaultExpiration(Duration.ofMillis(350));
            config.getCaffeine().setExpireAfterWrite(60_000L);
            config.getCaffeine().setExpireAfterAccess(60_000L);
            Cache cache = new MultiCacheManager(template, config).getCache("products");
            cache.put(key, "temporary");
            assertThat(cache.get(key).get()).isEqualTo("temporary");
            Thread.sleep(600);
            assertThat(Boolean.TRUE.equals(template.hasKey(redisKey))).isFalse();
            assertThat(cache.get(key)).as("L1 must not retain a value after Redis L2 TTL").isNull();
        } finally {
            template.delete(redisKey);
            connectionFactory.destroy();
        }
    }

    /**
     * 验证回填按远端剩余期限而非初始期限计时。
     */
    @Test
    void lateRedisRefillUsesActualRemainingTtlRatherThanBaseTtl() throws Exception {
        JedisConnectionFactory connectionFactory = factory();
        String prefix = "twoclient:pttl:refill:" + UUID.randomUUID();
        String key = "SKU-late";
        String redisKey = prefix + ":products:" + key;
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.afterPropertiesSet();

        try {
            MultiCacheConfig config = new MultiCacheConfig();
            config.setCachePrefix(prefix);
            config.getRedis().setDefaultExpiration(Duration.ofSeconds(30));
            config.getCaffeine().setExpireAfterWrite(60_000L);
            config.getCaffeine().setExpireAfterAccess(60_000L);
            Cache cache = new MultiCacheManager(template, config).getCache("products");

            // An external producer uses a shorter TTL than this cache's configured base.
            template.opsForValue().set(redisKey, "short-lived", Duration.ofMillis(500));
            Thread.sleep(220);
            assertThat(cache.get(key).get()).isEqualTo("short-lived");
            assertThat(((MultiCache) cache).getLocalCache().getIfPresent(key)).isEqualTo("short-lived");

            Thread.sleep(420);
            assertThat(Boolean.TRUE.equals(template.hasKey(redisKey))).isFalse();
            assertThat(cache.get(key)).as("Late L2 refills must honor Redis PTTL").isNull();
        } finally {
            template.delete(redisKey);
            connectionFactory.destroy();
        }
    }

    /**
     * 建立独立缓存节点的连接工厂。
     *
     * @return 独立连接工厂
     */
    private static JedisConnectionFactory factory() {
        RedisStandaloneConfiguration configuration =
                new RedisStandaloneConfiguration("127.0.0.1", 6379);
        configuration.setDatabase(0);
        JedisConnectionFactory result = new JedisConnectionFactory(configuration);
        result.afterPropertiesSet();
        return result;
    }
}
