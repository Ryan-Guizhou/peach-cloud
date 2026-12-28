package com.peach.redission.distributedlock.quickstart;

import com.peach.redission.distributedlock.quickstart.example.InventoryAnnotationLockExample;
import com.peach.redission.distributedlock.quickstart.example.InventoryTemplateLockExample;
import com.peach.redission.distributedlock.quickstart.store.InventoryStockStore;
import com.peach.redisson.quickstart.PeachRedissonQuickstartApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * 验证分布式锁：注解、Template 与并发竞争。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:55
 */
@SpringBootTest(classes = PeachRedissonQuickstartApplication.class, properties = "quickstart.distributedlock.demo.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class DistributedLockCapabilityTest {

    /**
     * 测试专用 Redis 容器。
     */
    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    /**
     * 配置分布式锁测试连接。
     *
     * @param registry 注册表
     */
    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("peach.redis.mode", () -> "standalone");
        registry.add("peach.redis.host", () -> REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        registry.add("peach.redis.password", () -> "");
        registry.add("peach.redis.database", () -> "0");
    }

    private final ApplicationContext applicationContext;

    private final InventoryStockStore stockStore;

    private final InventoryAnnotationLockExample annotationLockExample;

    private final InventoryTemplateLockExample templateLockExample;

    /**
     * 注解和模板操作同一个库存，便于核对互斥效果与代理装配。
     */
    @Autowired
    DistributedLockCapabilityTest(ApplicationContext applicationContext,
            InventoryStockStore stockStore,
            InventoryAnnotationLockExample annotationLockExample,
            InventoryTemplateLockExample templateLockExample) {
        this.applicationContext = applicationContext;
        this.stockStore = stockStore;
        this.annotationLockExample = annotationLockExample;
        this.templateLockExample = templateLockExample;
    }

    /**
     * 验证锁组件可脱离 Jedis 和模板使用。
     */
    @Test
    void independentStarterShouldNotRequireJedisOrRedisTemplate() {
        assertThat(applicationContext.containsBean("redissonClient")).isTrue();
        assertThat(applicationContext.containsBean("jedisConnectionFactory")).isFalse();
        assertThat(applicationContext.containsBean("redisTemplate")).isFalse();
    }

    /**
     * 验证注解锁保护库存扣减。
     */
    @Test
    void annotationShouldProtectDeduct() {
        stockStore.reset("sku-anno-t", 10);
        assertThat(annotationLockExample.deduct("sku-anno-t", 3)).isEqualTo(7);
        assertThat(stockStore.get("sku-anno-t")).isEqualTo(7);
    }

    /**
     * 验证编程式锁保护库存扣减。
     */
    @Test
    void templateShouldProtectDeduct() {
        stockStore.reset("sku-tpl-t", 5);
        assertThat(templateLockExample.deduct("sku-tpl-t", 2)).isEqualTo(3);
        assertThat(stockStore.get("sku-tpl-t")).isEqualTo(3);
    }

    /**
     * 验证并发争抢时串行执行。
     */
    @Test
    void templateShouldSerializeConcurrentCompete() {
        assertThatCode(() -> templateLockExample.competeOnce("sku-race-t"))
                .doesNotThrowAnyException();
        assertThat(stockStore.get("sku-race-t")).isZero();
    }
}
