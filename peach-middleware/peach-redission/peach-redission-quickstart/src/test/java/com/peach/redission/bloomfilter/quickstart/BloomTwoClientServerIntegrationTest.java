package com.peach.redission.bloomfilter.quickstart;

import com.peach.redis.bloom.autoconfigure.BloomFilterProperties;
import com.peach.redis.bloom.core.BloomStatus;
import com.peach.redis.bloom.core.BloomFilterManager;
import com.peach.redis.bloom.core.BloomFilterOptions;
import com.peach.redis.bloom.core.BloomResult;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 两个物理独立 RedissonClient 验证跨节点布隆分段扩容、元数据可见性。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
@EnabledIfEnvironmentVariable(named = "RUN_REDIS_CLIENT_IT", matches = "true")
class BloomTwoClientServerIntegrationTest {

    /**
     * 验证第二个客户端能读取新分段及独立计数。
     */
    @Test
    void secondClientSeesNewSegmentsAndIndependentCounters() {
        RedissonClient firstClient = client();
        RedissonClient secondClient = client();
        String namespace = "bloom-" + UUID.randomUUID();
        BloomFilterProperties properties = new BloomFilterProperties();
        properties.setInitialCapacity(2L);
        properties.setMaxSegments(8);
        BloomFilterManager first = new BloomFilterManager(firstClient, properties,
                CodecProvider.defaultJacksonCodec(), KeyNamingStrategy.defaultStrategy(),
                BloomScalePolicy.defaultPolicy(), "test");
        BloomFilterManager second = new BloomFilterManager(secondClient, properties,
                CodecProvider.defaultJacksonCodec(), KeyNamingStrategy.defaultStrategy(),
                BloomScalePolicy.defaultPolicy(), "test");

        try {
            first.getFilter(namespace).clear();
            first.<String>getFilter(namespace).rebuild(new BloomFilterOptions(2L, 0.001d), sink -> { });
            assertThat(second.<String>getFilter(namespace).check("never-added")).isEqualTo(BloomResult.DEFINITELY_NOT_EXIST);
            assertThat(first.<String>getFilter(namespace).add("sku-1")).isTrue();
            assertThat(first.<String>getFilter(namespace).add("sku-2")).isTrue();
            assertThat(first.getFilter(namespace).status().segments).isGreaterThanOrEqualTo(2);
            assertThat(first.<String>getFilter(namespace).add("sku-3")).isTrue();

            assertThat(second.<String>getFilter(namespace).check("sku-3") == BloomResult.MIGHT_EXIST).isTrue();
            assertThat(List.of("sku-1", "sku-2", "sku-3").stream().allMatch(sku -> second.<String>getFilter(namespace).check(sku) == BloomResult.MIGHT_EXIST)).isTrue();
            BloomStatus state = second.getFilter(namespace).status();
            assertThat(state.segmentStatuses).hasSizeGreaterThanOrEqualTo(2);
            assertThat(state.segmentStatuses.get(0).countApprox).isGreaterThanOrEqualTo(2L);
            assertThat(state.segmentStatuses.get(1).countApprox).isGreaterThanOrEqualTo(1L);
        } finally {
            try {
                first.getFilter(namespace).clear();
            } finally {
                secondClient.shutdown();
                firstClient.shutdown();
            }
        }
    }

    /**
     * 构造独立的过滤器访问客户端。
     *
     * @return 独立客户端
     */
    private static RedissonClient client() {
        Config config = new Config();
        config.useSingleServer().setAddress("redis://127.0.0.1:6379").setDatabase(0);
        return Redisson.create(config);
    }
}
