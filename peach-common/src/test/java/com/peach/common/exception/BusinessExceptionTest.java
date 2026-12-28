package com.peach.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证业务异常保留的错误信息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class BusinessExceptionTest {

    /**
     * 验证整数错误码在异常构造后保持不变。
     */
    @Test
    void integerCodeConstructorKeepsProvidedCode() {
        BusinessException exception = new BusinessException(409, "conflict");

        assertThat(exception.getCode()).isEqualTo("409");
        assertThat(exception.getMsg()).isEqualTo("conflict");
    }
}
