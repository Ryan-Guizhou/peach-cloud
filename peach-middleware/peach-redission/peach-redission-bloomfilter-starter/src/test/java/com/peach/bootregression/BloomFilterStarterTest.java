package com.peach.bootregression;

import com.peach.redis.bloom.autoconfigure.BloomFilterAutoConfiguration;
import com.peach.redis.bloom.core.BloomFilterManager;
import com.peach.redisson.autoconfigure.PeachRedissonAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 验证布隆 Starter 独立接入、自定义客户端名称和能力开关。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/12 11:00
 */
class BloomFilterStarterTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(BloomFilterAutoConfiguration.class,
                    PeachRedissonAutoConfiguration.class));

    /**
     * 验证应用可自行命名客户端。
     */
    @Test
    void clientCanHaveApplicationDefinedName() {
        RedissonClient client = mock(RedissonClient.class);
        runner.withBean("applicationRedisClient", RedissonClient.class, () -> client)
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(RedissonClient.class)
                            .hasSingleBean(BloomFilterManager.class);
                    verifyNoInteractions(client);
                });
    }

    /**
     * 验证业务提供的过滤器服务优先。
     */
    @Test
    void userBloomServiceTakesPrecedence() {
        BloomFilterManager service = mock(BloomFilterManager.class);
        runner.withBean("applicationRedisClient", RedissonClient.class, () -> mock(RedissonClient.class))
                .withBean(BloomFilterManager.class, () -> service)
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(BloomFilterManager.class);
                    assertThat(context.getBean(BloomFilterManager.class)).isSameAs(service);
                });
    }

    /**
     * 验证同时禁用过滤器与客户端时不创建运行组件。
     */
    @Test
    void disabledBloomAndClientCreateNoRuntime() {
        runner.withPropertyValues("peach.redis.bloom.enabled=false", "peach.redis.redisson.enabled=false")
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(BloomFilterManager.class)
                        .doesNotHaveBean(RedissonClient.class));
    }
}
