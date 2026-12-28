package com.peach.redis.autoconfigure;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisNode;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 自定义 RedisConnectionFactory 退让与可选开关验证。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
class PeachRedisAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PeachRedisAutoConfiguration.class));

    /**
     * 验证保留应用提供的连接工厂。
     */
    @Test
    void respectsExistingRedisConnectionFactory() {
        RedisConnectionFactory userFactory = mock(RedisConnectionFactory.class);
        runner.withBean(RedisConnectionFactory.class, () -> userFactory)
                .withPropertyValues("peach.redis.host=127.0.0.1:6379")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBeansOfType(RedisConnectionFactory.class)).hasSize(1);
                    assertThat(context.getBean(RedisConnectionFactory.class)).isSameAs(userFactory);
                });
    }

    /**
     * 验证禁用 Redis 时不创建工厂。
     */
    @Test
    void disabledRedisDoesNotCreateFactory() {
        runner.withPropertyValues("peach.redis.enabled=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBeansOfType(RedisConnectionFactory.class)).isEmpty();
                });
    }

    /**
     * 验证数据节点与哨兵分别绑定凭证。
     */
    @Test
    void mapsDataAndSentinelCredentialsToDistinctJedisFields() {
        PeachRedisProperties properties = new PeachRedisProperties();
        properties.setUsername("data-user");
        properties.setPassword("data-secret");
        properties.setSentinelUsername("monitor-user");
        properties.setSentinelPassword("monitor-secret");
        RedisSentinelConfiguration config = PeachRedisAutoConfiguration.sentinel(
                properties, Set.of(new RedisNode("127.0.0.1", 26379)));

        assertThat(config.getUsername()).isEqualTo("data-user");
        assertThat(new String(config.getPassword().get())).isEqualTo("data-secret");
        assertThat(config.getSentinelUsername()).isEqualTo("monitor-user");
        assertThat(new String(config.getSentinelPassword().get())).isEqualTo("monitor-secret");
    }

    /**
     * 验证集群用户名映射且拒绝非零库。
     */
    @Test
    void mapsClusterAclUsernameAndRejectsNonzeroDatabase() {
        PeachRedisProperties properties = new PeachRedisProperties();
        properties.setUsername("cluster-user");
        RedisClusterConfiguration config = PeachRedisAutoConfiguration.cluster(
                properties, Set.of(new RedisNode("127.0.0.1", 7001)));
        assertThat(config.getUsername()).isEqualTo("cluster-user");

        properties.setDatabase(1);
        Assertions.assertThatThrownBy(() -> PeachRedisAutoConfiguration.cluster(
                properties, Set.of(new RedisNode("127.0.0.1", 7001))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("database 0");
    }

}
