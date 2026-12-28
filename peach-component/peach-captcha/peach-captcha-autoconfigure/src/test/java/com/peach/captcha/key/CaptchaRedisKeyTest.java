package com.peach.captcha.key;

import com.peach.common.key.KeyBuilder;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证验证码缓存键的组成与隔离。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 19:00
 */
class CaptchaRedisKeyTest {

    @Test
    void shouldBuildCaptchaFrequencyLimitKey() {
        String key = KeyBuilder.from(CaptchaRedisKey.CAPTCHA_REQ_LIMIT, "client-1", "GET").getRealKey();

        assertThat(key).isEqualTo("PEACH:CAPTCHA:REQ:LIMIT:client-1-GET");
    }

    /**
     * 验证运行期验证码键格式。
     */
    @Test
    void shouldBuildRunningCaptchaKeys() {
        assertThat(KeyBuilder.from(CaptchaRedisKey.RUNNING_CAPTCHA, "token-1").getRealKey())
                .isEqualTo("PEACH:CAPTCHA:RUNNING:token-1");
        assertThat(KeyBuilder.from(CaptchaRedisKey.RUNNING_CAPTCHA_SECOND, "token-2").getRealKey())
                .isEqualTo("PEACH:CAPTCHA:RUNNING:SECOND:token-2");
    }
}
