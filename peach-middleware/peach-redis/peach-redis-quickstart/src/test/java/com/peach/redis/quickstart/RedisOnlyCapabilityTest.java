package com.peach.redis.quickstart;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Redis-only Starter 在真实 Redis 上的独立启动验证。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
// 先关闭 Spring 监听器，再由容器扩展释放 Redis，避免停机期间持续重连。
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(classes = com.peach.redis.quickstart.PeachRedisQuickstartApplication.class, properties = "quickstart.redis.demo.enabled=false")
class RedisOnlyCapabilityTest {
    /**
     * 验证远程缓存的 Redis 容器。
     */
    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(
            DockerImageName.parse("redis:7.2-alpine")).withExposedPorts(6379);

    /**
     * 配置单独启用的 Redis 客户端。
     *
     * @param properties 组件配置
     */
    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) {
        properties.add("peach.redis.host",
                () -> REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        properties.add("peach.redis.password", () -> "");
        properties.add("peach.redis.database", () -> "0");
    }

    private final ApplicationContext context;

    private final StringRedisTemplate redis;

    @Autowired
    RedisOnlyCapabilityTest(ApplicationContext context,
            StringRedisTemplate redis) {
        this.context = context;
        this.redis = redis;
    }

    /**
     * 验证仅启用 Jedis 时不创建 Redisson。
     */
    @Test
    void redisOnlyStarterShouldUseJedisAndNotCreateRedisson() {
        assertThat(context.getBeansOfType(RedisConnectionFactory.class)).hasSize(1);
        assertThat(context.getBean(RedisConnectionFactory.class))
                .isInstanceOf(JedisConnectionFactory.class);
        assertThat(context.containsBean("redissonClient")).isFalse();
        String key = "quickstart:redis-only:test";
        try {
            redis.opsForValue().set(key, "ok", Duration.ofSeconds(30));
            assertThat(redis.opsForValue().get(key)).isEqualTo("ok");
        } finally {
            redis.delete(key);
        }
    }
}
