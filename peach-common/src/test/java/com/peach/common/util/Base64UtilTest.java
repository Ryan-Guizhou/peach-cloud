package com.peach.common.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 Base64 文本编解码的兼容行为。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class Base64UtilTest {

    /**
     * 验证标准 Base64 编解码往返一致。
     */
    @Test
    void shouldEncodeAndDecodeStandardBase64String() {
        String encoded = Base64Util.encodeToString("peach-common".getBytes(StandardCharsets.UTF_8));

        assertThat(encoded).isEqualTo("cGVhY2gtY29tbW9u");
        assertThat(new String(Base64Util.decodeFromString(encoded), StandardCharsets.UTF_8)).isEqualTo("peach-common");
    }

    @Test
    void shouldReturnEmptyBytesForBlankDecodeInput() {
        assertThat(Base64Util.decodeFromString(" ")).isEmpty();
        assertThat(Base64Util.safeDecodeFromString(null)).isEmpty();
    }
}
