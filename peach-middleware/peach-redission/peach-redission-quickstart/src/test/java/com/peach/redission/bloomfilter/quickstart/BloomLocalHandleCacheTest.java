package com.peach.redission.bloomfilter.quickstart;

import com.peach.redis.bloom.autoconfigure.BloomFilterProperties;
import com.peach.redis.bloom.core.BloomFilterManager;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 动态句柄不缓存远程分段参数，获取时不创建 Redis 数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
class BloomLocalHandleCacheTest {
    @Test
    void shouldCreateIndependentLightweightHandles() {
        RedissonClient client = mock(RedissonClient.class);
        BloomFilterManager manager = new BloomFilterManager(client, new BloomFilterProperties(),
                CodecProvider.defaultJacksonCodec(), KeyNamingStrategy.defaultStrategy(),
                BloomScalePolicy.defaultPolicy(), "test");
        assertThat(manager.getFilter("dynamic")).isNotSameAs(manager.getFilter("dynamic"));
        verifyNoInteractions(client);
    }

    @Test
    void shouldRejectNonPositiveCapacity() {
        BloomFilterProperties props = new BloomFilterProperties();
        assertThatThrownBy(() -> props.setInitialCapacity(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
