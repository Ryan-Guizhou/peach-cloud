package com.peach.common.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 保护字符串工具对历史输入的处理约定。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class StringUtilCompatibilityTest {

    /**
     * 验证历史字符串方法对空值保持兼容。
     */
    @Test
    void shouldKeepLegacyHelpersAndHandleNullSafely() {
        assertThat(StringUtil.getUUID()).hasSize(32).doesNotContain("-");
        assertThat(StringUtil.toChinese(120)).isEqualTo("一百二十零");
        assertThat(StringUtil.lineToHumpOthersNoChange(null)).isEmpty();
        assertThat(StringUtil.humpToLine(null)).isEmpty();
    }
}
