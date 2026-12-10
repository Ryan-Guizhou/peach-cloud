package com.peach.redission.bloomfilter.quickstart;

import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import com.peach.redission.bloomfilter.quickstart.provider.CustomCodecProvider;
import com.peach.redission.bloomfilter.quickstart.provider.CustomKeyNamingStrategy;
import com.peach.redission.bloomfilter.quickstart.provider.CustomScalePolicy;
import org.junit.jupiter.api.Test;

import java.util.ServiceLoader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * 守住迁移后的 SPI 注册、命名隔离和扩容溢出拒绝，不连接 Redis。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10
 */
class BloomSpiCapabilityTest {

    @Test
    void shouldDiscoverAllCustomProviders() {
        assertThat(ServiceLoader.load(BloomScalePolicy.class).stream().map(ServiceLoader.Provider::type))
                .contains(CustomScalePolicy.class);
        assertThat(ServiceLoader.load(CodecProvider.class).stream().map(ServiceLoader.Provider::type))
                .contains(CustomCodecProvider.class);
        assertThat(ServiceLoader.load(KeyNamingStrategy.class).stream().map(ServiceLoader.Provider::type))
                .contains(CustomKeyNamingStrategy.class);
    }

    @Test
    void shouldKeepBusinessNamespacesDistinct() {
        CustomKeyNamingStrategy naming = new CustomKeyNamingStrategy();

        assertThat(naming.segmentsKey("peach:qs", "user"))
                .isNotEqualTo(naming.segmentsKey("peach:qs", "order"));
    }

    @Test
    void shouldRejectCapacityOverflow() {
        assertThatExceptionOfType(ArithmeticException.class)
                .isThrownBy(() -> new CustomScalePolicy().nextCapacity(Long.MAX_VALUE, 2.0d));
    }
}
