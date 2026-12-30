package com.peach.redission.bloomfilter.quickstart;

import com.peach.redis.bloom.autoconfigure.BloomFilterProperties;
import com.peach.redis.bloom.core.BloomStatus;
import com.peach.redis.bloom.core.BloomFilterManager;
import com.peach.redis.bloom.core.BloomFilterOptions;
import com.peach.redis.bloom.core.BloomResult;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import com.peach.redission.bloomfilter.quickstart.example.SkuBatchExample;
import com.peach.redission.bloomfilter.quickstart.example.SkuMembershipExample;
import com.peach.redission.bloomfilter.quickstart.example.SkuStatusClearExample;
import com.peach.redisson.quickstart.PeachRedissonQuickstartApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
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
 * 验证 BloomFilterManager 对外能力：成员判断、批量与状态清理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:00
 */
@SpringBootTest(classes = PeachRedissonQuickstartApplication.class, properties = "quickstart.bloomfilter.demo.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class BloomFilterCapabilityTest {

    /**
     * 测试专用 Redis 容器。
     */
    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    /**
     * 配置布隆过滤器测试连接。
     *
     * @param registry 注册表
     */
    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("peach.redis.mode", () -> "standalone");
        registry.add("peach.redis.host", () -> REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        registry.add("peach.redis.password", () -> "");
        registry.add("peach.redis.database", () -> "0");
        registry.add("peach.redis.bloom.enabled", () -> "true");
    }

    private final RedissonClient redissonClient;

    private final SkuMembershipExample skuMembershipExample;

    private final SkuBatchExample skuBatchExample;

    private final SkuStatusClearExample skuStatusClearExample;

    /**
     * 使用 Redisson 客户端核对单条、批量成员判断及清理后的过滤器状态。
     */
    @Autowired
    BloomFilterCapabilityTest(RedissonClient redissonClient,
            SkuMembershipExample skuMembershipExample,
            SkuBatchExample skuBatchExample,
            SkuStatusClearExample skuStatusClearExample) {
        this.redissonClient = redissonClient;
        this.skuMembershipExample = skuMembershipExample;
        this.skuBatchExample = skuBatchExample;
        this.skuStatusClearExample = skuStatusClearExample;
    }

    /**
     * 清理示例过滤器分段。
     */
    @BeforeEach
    void clean() {
        skuMembershipExample.clear();
        skuBatchExample.clear();
        skuStatusClearExample.clear();
    }

    /**
     * 验证能区分已加入和未加入的商品。
     */
    @Test
    void membershipShouldDetectPresentAndAbsentSku() {
        skuMembershipExample.resetAndInit();
        skuMembershipExample.add("sku-4001");

        assertThat(skuMembershipExample.mightContain("sku-4001")).isTrue();
        assertThat(skuMembershipExample.mightContain("sku-missing")).isFalse();
    }

    /**
     * 验证批量成员判断要求全部存在。
     */
    @Test
    void batchShouldRequireEveryValueToBePresent() {
        skuBatchExample.resetAndInit();
        List<String> skus = List.of("sku-batch-1", "sku-batch-2", "sku-batch-3");
        skuBatchExample.addAll(skus);

        assertThat(skuBatchExample.mightContainAll(skus)).isTrue();
        assertThat(skuBatchExample.mightContainAll(List.of("sku-batch-1", "sku-absent"))).isFalse();
    }

    /**
     * 验证分段状态可查且清空后成员消失。
     */
    @Test
    void statusShouldReportSegmentsAndClearShouldRemoveValues() {
        skuStatusClearExample.resetInitAndAdd("sku-status-1");

        BloomStatus status = skuStatusClearExample.status();
        assertThat(status).isNotNull();
        assertThat(status.segments).isGreaterThanOrEqualTo(1);
        assertThat(skuStatusClearExample.segments()).isGreaterThanOrEqualTo(1);
        assertThat(skuStatusClearExample.check("sku-status-1")).isEqualTo(BloomResult.MIGHT_EXIST);

        skuStatusClearExample.clear();
        assertThat(skuStatusClearExample.check("sku-status-1")).isEqualTo(BloomResult.UNKNOWN);
        assertThat(skuStatusClearExample.segments()).isZero();
    }
    /**
     * 验证其他实例能看到新分段和独立计数。
     */
    @Test
    void anotherServiceShouldSeeNewSegmentsAndIndependentCounters() {
        String namespace = "bloom-recovery-27";
        BloomFilterProperties props = new BloomFilterProperties();
        props.setInitialCapacity(2L);
        props.setMaxSegments(8);

        BloomFilterManager first = new BloomFilterManager(redissonClient, props,
                CodecProvider.defaultJacksonCodec(), KeyNamingStrategy.defaultStrategy(), BloomScalePolicy.defaultPolicy(), "test");
        BloomFilterManager second = new BloomFilterManager(redissonClient, props,
                CodecProvider.defaultJacksonCodec(), KeyNamingStrategy.defaultStrategy(), BloomScalePolicy.defaultPolicy(), "test");
        first.getFilter(namespace).clear();
        try {
            first.<String>getFilter(namespace).rebuild(new BloomFilterOptions(2L, 0.001d), sink -> { });
            // Prime the second service's lookup before the first service scales.
            assertThat(second.<String>getFilter(namespace).check("not-yet-added")).isEqualTo(BloomResult.DEFINITELY_NOT_EXIST);
            assertThat(first.<String>getFilter(namespace).add("sku-1")).isTrue();
            assertThat(first.<String>getFilter(namespace).add("sku-2")).isTrue();
            assertThat(first.getFilter(namespace).status().segments).isGreaterThanOrEqualTo(2);
            assertThat(first.<String>getFilter(namespace).add("sku-3")).isTrue();
            // The second instance must not use an old segment-name snapshot.
            assertThat(second.<String>getFilter(namespace).check("sku-3") == BloomResult.MIGHT_EXIST).isTrue();
            assertThat(List.of("sku-1", "sku-2", "sku-3").stream().allMatch(sku -> second.<String>getFilter(namespace).check(sku) == BloomResult.MIGHT_EXIST)).isTrue();

            BloomStatus status = first.getFilter(namespace).status();
            assertThat(status.segmentStatuses).hasSizeGreaterThanOrEqualTo(2);
            assertThat(status.segmentStatuses.get(0).countApprox).isGreaterThanOrEqualTo(2);
            assertThat(status.segmentStatuses.get(1).countApprox).isGreaterThanOrEqualTo(1);
        } finally {
            first.getFilter(namespace).clear();
        }
    }

    /**
     * 验证新分段不继承历史共享计数。
     */
    @Test
    void legacySharedCountMustNotBeReusedForNewSegments() {
        String namespace = "bloom-legacy-27";
        BloomFilterProperties props = new BloomFilterProperties();
        BloomFilterManager service = new BloomFilterManager(redissonClient, props,
                CodecProvider.defaultJacksonCodec(), KeyNamingStrategy.defaultStrategy(), BloomScalePolicy.defaultPolicy(), "test");
        service.getFilter(namespace).clear();
        String legacyCounterKey = "bloom-legacy:" + namespace + ":count";
        try {
            redissonClient.getAtomicLong(legacyCounterKey).set(99999L);
            service.<String>getFilter(namespace).rebuild(new BloomFilterOptions(8L, 0.001d), sink -> { });
            service.<String>getFilter(namespace).add("legacy-sku");
            assertThat(service.getFilter(namespace).status().totalCountApprox).isLessThan(99999L);
        } finally {
            service.getFilter(namespace).clear();
            redissonClient.getAtomicLong(legacyCounterKey).delete();
        }
    }

}
