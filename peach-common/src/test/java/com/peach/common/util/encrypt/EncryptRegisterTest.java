package com.peach.common.util.encrypt;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证加密实现的注册与解析。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class EncryptRegisterTest {

    /**
     * 验证注册空白加密类型时给出明确错误。
     */
    @Test
    void shouldRejectBlankTypeWithReadableException() {
        assertThatThrownBy(() -> EncryptRegister.getProvider(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Encrypt type must not be blank");
    }
}
