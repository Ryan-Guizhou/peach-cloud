package com.peach.common.constant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SaTokenConstantTest {

    @Test
    void shouldIsolateApiPermissionCacheByOrganization() {
        String first = SaTokenConstant.userApiResourceCacheKey("user-1", "org-a");
        String second = SaTokenConstant.userApiResourceCacheKey("user-1", "org-b");

        assertThat(first).isNotEqualTo(second);
        assertThat(SaTokenConstant.userApiResourceCacheKey("user-1", "org-a")).isEqualTo(first);
    }
}
