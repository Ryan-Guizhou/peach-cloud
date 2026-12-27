package com.peach.redis.multicache.quickstart;

import com.peach.redis.config.CaffeineCacheConfig;
import com.peach.redis.config.MultiCacheConfig;
import com.peach.redis.manager.MultiCacheManager;
import com.peach.redis.multicache.quickstart.domain.Product;
import com.peach.redis.multicache.quickstart.example.ProductAnnotationCacheExample;
import com.peach.redis.multicache.quickstart.example.ProductManagerCacheExample;
import com.peach.redis.multicache.quickstart.example.ScopedCacheExample;
import com.peach.redis.multicache.quickstart.store.InMemoryProductStore;
import com.peach.redis.quickstart.PeachRedisQuickstartApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证 MultiCache 的 CacheManager 注入、注解用法，以及 L1/L2 分层命中。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:40
 */
@SpringBootTest(classes = PeachRedisQuickstartApplication.class, properties = "quickstart.multicache.demo.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class MulticacheCapabilityTest {

    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("peach.redis.mode", () -> "standalone");
        registry.add("peach.redis.host", () -> REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        registry.add("peach.redis.password", () -> "");
        registry.add("peach.redis.database", () -> "0");
    }

    private final ProductManagerCacheExample managerExample;

    private final ProductAnnotationCacheExample annotationExample;

    private final InMemoryProductStore productStore;

    private final ScopedCacheExample scopedExample;

    private final MultiCacheManager scopedCacheManager;

    /**
     * 构造器注入示例 Bean 与共享缓存管理器。
     * @param managerExample 编程式缓存示例
     * @param annotationExample 注解式缓存示例
     * @param productStore 内存商品存储
     * @param scopedExample 作用域缓存示例
     * @param scopedCacheManager 共享缓存管理器
     */
    @Autowired
    MulticacheCapabilityTest(ProductManagerCacheExample managerExample,
            ProductAnnotationCacheExample annotationExample,
            InMemoryProductStore productStore,
            ScopedCacheExample scopedExample,
            MultiCacheManager scopedCacheManager) {
        this.managerExample = managerExample;
        this.annotationExample = annotationExample;
        this.productStore = productStore;
        this.scopedExample = scopedExample;
        this.scopedCacheManager = scopedCacheManager;
    }

    @BeforeEach
    void setUp() {
        managerExample.evict("P1001");
        managerExample.evict("P1002");
        annotationExample.evict("P1001");
        productStore.resetLoadCount();
    }

    @Test
    void strongReferenceConfigurationShouldCreateCacheWithoutException() {
        MultiCacheConfig config = new MultiCacheConfig();
        config.getCaffeine().setKeyStrength(CaffeineCacheConfig.CaffeineStrength.STRONG);
        config.getCaffeine().setValueStrength(CaffeineCacheConfig.CaffeineStrength.STRONG);
        MultiCacheManager cacheManager = new MultiCacheManager(Mockito.mock(RedisTemplate.class), config);
        assertThat(cacheManager.getCache("strong-reference")).isNotNull();
    }

    @Test
    void loaderExceptionShouldPreserveOriginalCause() {
        MultiCacheConfig config = new MultiCacheConfig();
        RedisTemplate redis = Mockito.mock(RedisTemplate.class);
        Mockito.when(redis.opsForValue()).thenReturn(Mockito.mock(ValueOperations.class));
        MultiCacheManager cacheManager = new MultiCacheManager(redis, config);
        Cache cache = cacheManager.getCache("loader-error");
        assertThatThrownBy(() -> cache.get("missing", () -> {
            throw new IOException("load failed");
        })).isInstanceOf(Cache.ValueRetrievalException.class).hasCauseInstanceOf(IOException.class);
    }

    @Test
    void cacheManagerShouldPutGetAndReloadAfterEvict() {
        Product cached = managerExample.putThenGet("P1001");
        assertThat(cached).isNotNull();
        assertThat(cached.getId()).isEqualTo("P1001");

        productStore.resetLoadCount();
        Product first = managerExample.getOrLoad("P1002");
        Product second = managerExample.getOrLoad("P1002");
        assertThat(first).isNotNull();
        assertThat(second.getName()).isEqualTo(first.getName());
        assertThat(productStore.loadCount()).isEqualTo(1);

        managerExample.evict("P1002");
        productStore.resetLoadCount();
        Product afterEvict = managerExample.getOrLoad("P1002");
        assertThat(afterEvict).isNotNull();
        assertThat(productStore.loadCount()).isEqualTo(1);
    }

    @Test
    void shouldHitRedisAndRefillLocalAfterClearLocal() {
        Product restored = managerExample.proveLocalMissHitsRedis("P1001");
        assertThat(restored).isNotNull();
        assertThat(restored.getId()).isEqualTo("P1001");
        assertThat(productStore.loadCount()).isZero();
    }

    @Test
    void annotationShouldCacheAndReloadAfterEvict() {
        Product first = annotationExample.getById("P1001");
        Product second = annotationExample.getById("P1001");
        assertThat(first).isNotNull();
        assertThat(second.getName()).isEqualTo(first.getName());
        assertThat(productStore.loadCount()).isEqualTo(1);

        annotationExample.evict("P1001");
        productStore.resetLoadCount();
        Product afterEvict = annotationExample.getById("P1001");
        assertThat(afterEvict).isNotNull();
        assertThat(productStore.loadCount()).isEqualTo(1);
    }
    @Test
    void shouldShareAnnotationAndManualEvictionKeysWithinScope() {
        String id = "scoped-" + UUID.randomUUID();
        try {
            assertThat(scopedExample.find("catalog", id)).isEqualTo("catalog:" + id);
            Cache catalog = scopedCacheManager.getCache("scoped-product:catalog");
            assertThat(catalog).isNotNull();
            catalog.put(id, "cached-value");
            assertThat(scopedExample.find("catalog", id)).isEqualTo("cached-value");
            assertThat(scopedExample.find("inventory", id)).isEqualTo("inventory:" + id);
            scopedExample.evictManually("catalog", id);
            assertThat(scopedExample.find("catalog", id)).isEqualTo("catalog:" + id);
        } finally {
            scopedExample.evict("catalog", id);
            scopedExample.evict("inventory", id);
        }
    }
}
