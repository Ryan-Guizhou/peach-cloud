package com.peach.common.util;

import com.peach.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证条件成立时抛出的业务异常。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class ThrowUtilTest {

    /**
     * 验证条件成立时抛出指定异常。
     */
    @Test
    void shouldThrowProvidedExceptionWhenConditionIsTrue() {
        IllegalStateException exception = new IllegalStateException("bad state");

        assertThatThrownBy(() -> ThrowUtil.throwIf(true, exception))
                .isSameAs(exception);
    }

    @Test
    void shouldNotCreateSupplierExceptionWhenConditionIsFalse() {
        assertThatCode(() -> ThrowUtil.throwIf(false, () -> new IllegalStateException("should not throw")))
                .doesNotThrowAnyException();
    }

    /**
     * 验证消息形式的断言产生业务异常。
     */
    @Test
    void shouldThrowBusinessExceptionForMessage() {
        assertThatThrownBy(() -> ThrowUtil.throwIf(true, "business failed"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("business failed");
    }
}
