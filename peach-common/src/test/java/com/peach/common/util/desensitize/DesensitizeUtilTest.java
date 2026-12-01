package com.peach.common.util.desensitize;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证秘密完全遮蔽及错误消息脱敏边界，防止短值完整泄露。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 12:00
 */
class DesensitizeUtilTest {

    /**
     * 非空秘密无论长短均不保留原字符，通用 SECRET 入口使用相同规则。
     */
    @Test
    void shouldMaskEntireSecretForShortAndLongInputs() {
        for (String value : new String[]{"a", "ab", "abc", "abcd", "synthetic-long-input"}) {
            assertThat(DesensitizeUtil.maskSecret(value)).isEqualTo("****");
            assertThat(DesensitizeUtil.mask(value, DesensitizeType.SECRET)).isEqualTo("****");
        }
    }

    /**
     * 无内容输入保持原值，使空值语义不因秘密遮蔽发生变化。
     */
    @Test
    void shouldPreserveNullAndBlankSecrets() {
        assertThat(DesensitizeUtil.maskSecret(null)).isNull();
        assertThat(DesensitizeUtil.maskSecret("")).isEmpty();
        assertThat(DesensitizeUtil.maskSecret("  ")).isEqualTo("  ");
    }

    /**
     * 脱敏错误消息中的键值秘密和 Bearer 值，并去除换行。
     */
    @Test
    void shouldMaskSensitiveErrorValuesAndBearerToken() {
        String message = "password=abc123\nAuthorization: Bearer token-value; access_key=my-access; message";

        String sanitized = DesensitizeUtil.sanitizeErrorMessage(message, 200);

        assertThat(sanitized).doesNotContain("abc123", "token-value", "my-access", "\n");
        assertThat(sanitized).contains("password=***", "Bearer ***", "access_key=***");
    }

    @Test
    void shouldLimitSanitizedErrorMessageLength() {
        String sanitized = DesensitizeUtil.sanitizeErrorMessage("0123456789", 4);

        assertThat(sanitized).isEqualTo("0123");
    }
}
