package com.peach.auth.vo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证用户列表序列化隐藏继承的存储凭证，且保留公开用户字段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 13:45
 */
class UserViewSerializationTest {

    /**
     * 使用非空密码和用户标识，确保隐藏规则作用于 JSON 且 Java 属性仍可读取。
     *
     * @throws Exception Jackson 处理 JSON 失败时抛出
     */
    @Test
    void shouldOmitStoredPasswordFromUserListJson() throws Exception {
        var user = new UserVO();
        user.setUserId("serialization-regression-user");
        user.setPassword("persistence-fixture");
        var mapper = new ObjectMapper();

        var result = mapper.readTree(mapper.writeValueAsBytes(List.of(user))).get(0);

        assertThat(result.path("userId").asText()).isEqualTo(user.getUserId());
        assertThat(result.has("password")).isFalse();
        assertThat("persistence-fixture".equals(user.getPassword())).isTrue();
    }
}
