package com.peach.satoken.starter;

import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.same.SaSameUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.satoken.constant.SatokenConstant;
import com.peach.satoken.dao.PeachSaTokenDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Redis 7.2 上验证 Sa-Token DAO 真实持久化与 HTTP 登录、鉴权和退出闭环。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
@EnabledIfEnvironmentVariable(named = "RUN_REDIS_CLIENT_IT", matches = "true")
@SpringBootTest(classes = SaTokenStarterTestApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "quickstart.satoken.demo.enabled=false",
        "quickstart.satoken.demo.password=satoken-redis-integration",
        "peach.satoken.dao.enabled=true",
        "peach.redis.enabled=true",
        "peach.redis.mode=standalone",
        "peach.redis.host=127.0.0.1:6379",
        "peach.redis.database=0",
        "peach.redis.password="
})
@AutoConfigureMockMvc
class SaTokenRedisServerIntegrationTest {

    /**
     * 真实 Redis 可复用，随机身份使各轮测试的资料和会话相互隔离。
     */
    private static final String USER = UUID.randomUUID().toString();

    private final StringRedisTemplate redis;
    private final SaTokenDao persistence;

    private final RedisConnectionFactory connectionFactory;

    private final MockMvc mockMvc;

    private final ObjectMapper json;

    /**
     * 从 HTTP 登录结果追踪到 Redis 持久化记录，校验令牌的存取和失效。
     */
    @Autowired
    SaTokenRedisServerIntegrationTest(SaTokenDao persistence,
            RedisConnectionFactory connectionFactory,
            MockMvc mockMvc,
            StringRedisTemplate redis,
            ObjectMapper json) {
        this.persistence = persistence;
        this.connectionFactory = connectionFactory;
        this.mockMvc = mockMvc;
        this.redis = redis;
        this.json = json;
    }

    @DynamicPropertySource
    static void configureAccount(DynamicPropertyRegistry properties) {
        properties.add("quickstart.satoken.demo.username", () -> USER);
    }

    @AfterEach
    void removeProfile() {
        redis.delete(SatokenConstant.USER_PROFILE_CACHE_PREFIX + USER);
    }

    /**
     * 模拟账号资料同步后，使用真实过滤链检查登录、访问、登出和凭证失效。
     */
    @Test
    void shouldLoginPersistVerifyLogoutAndRejectUsingRedisDao() throws Exception {
        assertThat(persistence).isInstanceOf(PeachSaTokenDao.class);
        assertThat(connectionFactory).isInstanceOf(JedisConnectionFactory.class);

        redis.opsForHash().put(SatokenConstant.USER_PROFILE_CACHE_PREFIX + USER,
                SatokenConstant.USER_PROFILE_FIELD_USER_ID, USER);
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"satoken-redis-integration\"}".formatted(USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenValue").isNotEmpty())
                .andReturn();
        JsonNode data = json.readTree(result.getResponse().getContentAsString());
        String name = data.get("tokenName").asText();
        String value = data.get("tokenValue").asText();
        assertThat(value).isNotBlank();

        mockMvc.perform(get("/api/profile").header(name, value)
                        .header(SaSameUtil.SAME_TOKEN, SaSameUtil.getToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").value(USER));

        mockMvc.perform(post("/auth/logout").header(name, value)
                        .header(SaSameUtil.SAME_TOKEN, SaSameUtil.getToken()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/profile").header(name, value)
                        .header(SaSameUtil.SAME_TOKEN, SaSameUtil.getToken()))
                .andExpect(status().isUnauthorized());
    }
}
