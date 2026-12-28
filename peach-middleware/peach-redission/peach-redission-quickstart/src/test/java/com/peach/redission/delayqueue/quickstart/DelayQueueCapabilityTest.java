package com.peach.redission.delayqueue.quickstart;

import com.peach.redission.delayqueue.quickstart.example.OrderTimeoutDelayExample;
import com.peach.redisson.quickstart.PeachRedissonQuickstartApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证延迟队列：单消息与多消息消费确认。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:05
 */
@SpringBootTest(classes = PeachRedissonQuickstartApplication.class, properties = "quickstart.delayqueue.demo.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class DelayQueueCapabilityTest {

    /**
     * 测试专用 Redis 容器。
     */
    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    /**
     * 配置延迟队列测试连接。
     *
     * @param registry 注册表
     */
    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("peach.redis.mode", () -> "standalone");
        registry.add("peach.redis.host", () -> REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        registry.add("peach.redis.password", () -> "");
        registry.add("peach.redis.database", () -> "0");
        registry.add("peach.delay.queue.isolation-region-count", () -> "1");
        registry.add("peach.delay.queue.enabled", () -> "true");
    }

    private final OrderTimeoutDelayExample orderTimeoutDelayExample;

    @Autowired
    DelayQueueCapabilityTest(OrderTimeoutDelayExample orderTimeoutDelayExample) {
        this.orderTimeoutDelayExample = orderTimeoutDelayExample;
    }

    @Test
    void shouldSendAndConsumeSingleMessage() {
        String content = orderTimeoutDelayExample.sendAndAwait("ord-test-1");
        assertThat(content).contains("ord-test-1");
    }

    /**
     * 验证批量任务可以发送并消费。
     */
    @Test
    void shouldSendAndConsumeMultipleMessages() {
        List<String> received = orderTimeoutDelayExample.sendMultipleAndAwait("ord-test-multi", 3);
        assertThat(received).filteredOn(item -> item.contains("ord-test-multi")).hasSize(3);
        assertThat(received).anyMatch(s -> s.contains("ord-test-multi-1"));
        assertThat(received).anyMatch(s -> s.contains("ord-test-multi-2"));
        assertThat(received).anyMatch(s -> s.contains("ord-test-multi-3"));
    }
}
