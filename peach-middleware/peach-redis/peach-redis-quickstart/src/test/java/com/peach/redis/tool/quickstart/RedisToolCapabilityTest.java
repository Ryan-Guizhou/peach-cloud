package com.peach.redis.tool.quickstart;

import com.peach.redis.quickstart.PeachRedisQuickstartApplication;
import com.peach.redis.tool.RedisDao;
import com.peach.redis.tool.RedisDaoImpl;
import com.peach.redis.tool.quickstart.example.SessionStringExample;
import com.peach.redis.tool.quickstart.example.UserProfileHashExample;
import com.peach.redis.tool.quickstart.example.UserTagSetExample;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证 RedisDao 全方法示例覆盖、清理配置及集合扫描预算。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:50
 */
// 先关闭 Spring 监听器，再由容器扩展释放 Redis，避免停机期间持续重连。
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(classes = PeachRedisQuickstartApplication.class, properties = "quickstart.redis-tool.demo.enabled=false")
class RedisToolCapabilityTest {

    private final RedisConnectionFactory connectionFactory;

    private final SessionStringExample sessionStringExample;

    private final RedisDao redisDao;

    private final StringRedisTemplate stringRedisTemplate;

    private final UserProfileHashExample userProfileHashExample;

    private final UserTagSetExample userTagSetExample;

    private final RedisTemplate<?, ?> redisTemplate;

    /**
     * 构造器注入 Redis 连接、示例 Bean 与 DAO。
     *
     * @param connectionFactory Redis 连接工厂
     * @param sessionStringExample 会话字符串示例
     * @param redisDao Redis DAO
     * @param stringRedisTemplate 字符串模板
     * @param userProfileHashExample 用户档案哈希示例
     * @param userTagSetExample 用户标签集合示例
     * @param redisTemplate 通用 Redis 模板
     */
    @Autowired
    RedisToolCapabilityTest(RedisConnectionFactory connectionFactory,
            SessionStringExample sessionStringExample,
            RedisDao redisDao,
            StringRedisTemplate stringRedisTemplate,
            UserProfileHashExample userProfileHashExample,
            UserTagSetExample userTagSetExample,
            RedisTemplate<?, ?> redisTemplate) {
        this.connectionFactory = connectionFactory;
        this.sessionStringExample = sessionStringExample;
        this.redisDao = redisDao;
        this.stringRedisTemplate = stringRedisTemplate;
        this.userProfileHashExample = userProfileHashExample;
        this.userTagSetExample = userTagSetExample;
        this.redisTemplate = redisTemplate;
    }

    @Test
    void allOperationsAndCleanupModesShouldWork() throws Exception {
        RedisToolScenarioAssertions.verify(redisDao, connectionFactory);
    }

    /**
     * 验证键值操作的 Redis 容器。
     */
    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    /**
     * 绑定 Redis 工具示例的配置。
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

    /**
     * 清理工具测试使用的键。
     */
    @BeforeEach
    void clean() {
        sessionStringExample.delete("s-1001");
        userProfileHashExample.deleteProfile("u-2001");
        userTagSetExample.clear("u-2001");
    }

    /**
     * 验证会话字符串保存、读取和删除。
     */
    @Test
    void sessionStringShouldSaveGetAndDelete() {
        sessionStringExample.save("s-1001", "token-abc", Duration.ofMinutes(10));
        assertThat(sessionStringExample.exists("s-1001")).isTrue();
        assertThat(sessionStringExample.get("s-1001")).isEqualTo("token-abc");

        sessionStringExample.delete("s-1001");
        assertThat(sessionStringExample.exists("s-1001")).isFalse();
        assertThat(sessionStringExample.get("s-1001")).isNull();
    }

    /**
     * 验证带有效期写入具有原子性且最终过期。
     */
    @Test
    void ttlWriteShouldBeAtomicAndExpire() {
        String key = "test:redisdao:ttl";
        try {
            assertThat(redisDao.vSet(key, "expiring", 30L)).isTrue();
            assertThat(stringRedisTemplate.getExpire(key)).isBetween(1L, 30L);
        } finally {
            redisDao.delete(key);
        }
    }

    /**
     * 验证集合扫描使用实际键并限制数量。
     */
    @Test
    void collectionScansShouldUseActualKeysAndEnforceLimits() {
        String prefix = "test:collection:scan:" + UUID.randomUUID();
        String hash = prefix + ":hash";
        String set = prefix + ":set";
        String zset = prefix + ":zset";
        try {
            redisDao.hmSet(hash, "scan-a", "one");
            redisDao.hmSet(hash, "scan-b", "two");
            redisDao.sAdd(set, "alpha");
            redisDao.sAdd(set, "beta");
            redisDao.zAdd(zset, "first", 1.0);
            redisDao.zAdd(zset, "second", 2.0);

            assertThat(redisDao.hmScan(hash, 1))
                    .containsEntry("scan-a", "one").containsEntry("scan-b", "two");
            assertThat(redisDao.sScan(set, 1)).containsExactlyInAnyOrder("alpha", "beta");
            assertThat(redisDao.zScan(zset, 1))
                    .containsEntry("first", 1.0).containsEntry("second", 2.0);

            RedisDaoImpl bounded = new RedisDaoImpl(
                    redisTemplate);
            ReflectionTestUtils.setField(bounded, "scanMaxResults", 1);
            assertThatThrownBy(() -> bounded.hmScan(hash, 1))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("result limit");
            assertThatThrownBy(() -> bounded.sScan(set, 1))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("result limit");
            assertThatThrownBy(() -> bounded.zScan(zset, 1))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("result limit");
        } finally {
            redisDao.delete(hash);
            redisDao.delete(set);
            redisDao.delete(zset);
        }
    }

    /**
     * 验证缺失键不会报告续期成功。
     */
    @Test
    void missingKeyShouldNotReportSuccessfulTtlUpdate() {
        String key = "test:redisdao:missing:" + UUID.randomUUID();
        assertThat(redisDao.expire(key, Duration.ofSeconds(30))).isFalse();
        assertThat(redisDao.vSet(key, "value", 30L)).isTrue();
        assertThat(redisDao.expire(key, Duration.ofSeconds(20))).isTrue();
        redisDao.delete(key);
    }

    /**
     * 验证扫描和按模式删除不影响无关键。
     */
    @Test
    void scanShouldFindKeysAndDeletePatternWithoutTouchingOtherKeys() {
        String prefix = "test:scan:23:";
        String first = prefix + "first";
        String second = prefix + "second";
        String unrelated = "test:scan:keep";
        try {
            stringRedisTemplate.opsForValue().set(first, "one");
            stringRedisTemplate.opsForValue().set(second, "two");
            stringRedisTemplate.opsForValue().set(unrelated, "keep");

            assertThat(redisDao.scan(prefix + "*", null)).containsExactlyInAnyOrder(first, second);
            assertThat(redisDao.deletePattern(prefix + "*", 2)).isEqualTo(2L);
            assertThat(stringRedisTemplate.hasKey(first)).isFalse();
            assertThat(stringRedisTemplate.hasKey(second)).isFalse();
            assertThat(stringRedisTemplate.opsForValue().get(unrelated)).isEqualTo("keep");
        } finally {
            stringRedisTemplate.delete(first);
            stringRedisTemplate.delete(second);
            stringRedisTemplate.delete(unrelated);
        }
    }

    /**
     * 验证资料哈希支持读写与字段删除。
     */
    @Test
    void profileHashShouldWriteReadAndFieldDelete() {
        userProfileHashExample.saveProfile("u-2001", "Peach", "Shanghai");
        assertThat(userProfileHashExample.getNickname("u-2001")).isEqualTo("Peach");

        Map<Object, Object> all = userProfileHashExample.getAll("u-2001");
        assertThat(all).containsEntry("nickname", "Peach").containsEntry("city", "Shanghai");

        userProfileHashExample.removeCity("u-2001");
        assertThat(userProfileHashExample.getAll("u-2001")).containsKey("nickname").doesNotContainKey("city");
    }

    /**
     * 验证标签集合可添加、列举和移除。
     */
    @Test
    void tagSetShouldAddListAndRemove() {
        userTagSetExample.addTags("u-2001", "vip", "beta", "cn");
        Set<Object> tags = userTagSetExample.listTags("u-2001");
        assertThat(tags).contains("vip", "beta", "cn");

        userTagSetExample.removeTag("u-2001", "beta");
        assertThat(userTagSetExample.listTags("u-2001")).contains("vip", "cn").doesNotContain("beta");
    }
}
