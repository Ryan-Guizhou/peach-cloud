package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.LoginInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 未分配角色的用户登录后仍返回空权限集合，避免客户端把成功登录误报为失败。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 17:52
 */
class LoginInfoSerializationTest {

    /**
     * 验证全局忽略空值时仍保留登录结果的空集合。
     */
    @Test
    void shouldPreserveEmptyCollectionsWhenGlobalSerializationOmitsEmptyValues() throws Exception {
        var mapper = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
        var result = mapper.readTree(mapper.writeValueAsBytes(new LoginInfo()));

        for (String field : List.of("userOrgList", "roleList", "menuList", "routerList", "resourceList", "permissionList")) {
            assertThat(result.has(field)).as(field).isTrue();
            assertThat(result.get(field).isArray()).as(field).isTrue();
            assertThat(result.get(field).size()).as(field).isZero();
        }
    }
}
