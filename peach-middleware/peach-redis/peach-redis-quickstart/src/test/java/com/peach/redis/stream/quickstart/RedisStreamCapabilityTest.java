package com.peach.redis.stream.quickstart;

import com.peach.redis.quickstart.PeachRedisQuickstartApplication;
import com.peach.redis.stream.RedisStreamHandler;
import com.peach.redis.stream.quickstart.example.OrderStreamExample;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * 验证 Redis Stream：push/consume 与同 RecordId 幂等去重。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:50
 */
// 先关闭 Spring 监听器，再由容器扩展释放 Redis，避免停机期间持续重连。
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(classes = PeachRedisQuickstartApplication.class, properties = "quickstart.stream.demo.enabled=false")
class RedisStreamCapabilityTest {

    /**
     * 验证消息流的 Redis 容器。
     */
    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    /**
     * 绑定消息流示例的连接配置。
     *
     * @param registry 注册表
     */
    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("peach.redis.mode", () -> "standalone");
        registry.add("peach.redis.host", () -> REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        registry.add("peach.redis.password", () -> "");
        registry.add("peach.redis.database", () -> "0");
        registry.add("peach.redis.stream.enable", () -> "true");
        registry.add("peach.redis.stream.stream-name", () -> "order-status");
        registry.add("peach.redis.stream.consumer-group", () -> "order-status-group");
        registry.add("peach.redis.stream.consumer-name", () -> "order-status-consumer");
        registry.add("peach.redis.stream.consumer-type", () -> "group");
    }

    private final OrderStreamExample orderStreamExample;

    private final RedisStreamHandler streamHandler;

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 通过消费处理器和原始 Redis 数据交叉检查订单消息的交付。
     */
    @Autowired
    RedisStreamCapabilityTest(OrderStreamExample orderStreamExample,
            RedisStreamHandler streamHandler,
            StringRedisTemplate stringRedisTemplate) {
        this.orderStreamExample = orderStreamExample;
        this.streamHandler = streamHandler;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 验证已有消息流的消费组绑定可重复执行。
     */
    @Test
    void groupBindingMustBeIdempotentOnExistingStream() {
        String stream = "order-status";
        String group = "order-status-secondary-test";
        stringRedisTemplate.opsForStream().add(
                StreamRecords.newRecord()
                        .in(stream).ofObject("bootstrap"));
        assertThatCode(() -> streamHandler.streamBindingGroup(stream, group)).doesNotThrowAnyException();
        assertThatCode(() -> streamHandler.streamBindingGroup(stream, group)).doesNotThrowAnyException();
    }

    @Test
    void shouldPushAndConsumeOrderStatus() {
        String payload = orderStreamExample.pushAndConsume("ord-test-1", "SHIPPED");
        assertThat(payload).contains("ord-test-1").contains("SHIPPED");
    }

    @Test
    void shouldSkipDuplicateRecordId() {
        assertThatCode(() -> orderStreamExample.pushThenReplayDuplicate("ord-test-dup", "PAID"))
                .doesNotThrowAnyException();
    }
}
