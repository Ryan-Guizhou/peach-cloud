package com.peach.common.constant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证会话相关常量的约定值。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/6 11:19
 */
class SaTokenConstantTest {

    /**
     * 验证接口权限缓存按机构隔离。
     */
    @Test
    void shouldIsolateApiPermissionCacheByOrganization() {
        String first = SaTokenConstant.userApiResourceCacheKey("user-1", "org-a");
        String second = SaTokenConstant.userApiResourceCacheKey("user-1", "org-b");

        assertThat(first).isNotEqualTo(second);
        assertThat(SaTokenConstant.userApiResourceCacheKey("user-1", "org-a")).isEqualTo(first);
    }
}
