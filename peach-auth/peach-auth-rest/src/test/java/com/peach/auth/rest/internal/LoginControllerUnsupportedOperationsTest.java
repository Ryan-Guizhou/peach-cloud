package com.peach.auth.rest.internal;

import com.peach.auth.service.IUserService;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.response.Response;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 未开放的账号写入入口必须返回失败，避免未执行操作却向调用方声明成功。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 14:14
 */
class LoginControllerUnsupportedOperationsTest {

    /**
     * 直接调用真实控制器，验证每个占位入口都不返回成功响应。
     *
     * @param name 账号操作名称
     * @param operation 控制器操作
     */
    @ParameterizedTest
    @MethodSource("operations")
    void shouldRejectUnavailableAccountOperations(String name, Supplier<Response> operation) {
        assertThat(operation.get().isSuccess()).as(name).isFalse();
    }

    /**
     * 为参数化测试提供所有尚未开放的真实控制器入口。
     *
     * @return 操作名称与对应的方法引用
     */
    private static Stream<Arguments> operations() {
        LoginController controller = new LoginController(mock(IUserService.class), mock(CaptchaService.class), null, null);
        return Stream.of(
                Arguments.of("forget", (Supplier<Response>) controller::forget),
                Arguments.of("reset", (Supplier<Response>) controller::reset),
                Arguments.of("changePassword", (Supplier<Response>) controller::changePassword),
                Arguments.of("changeInfo", (Supplier<Response>) controller::changeInfo),
                Arguments.of("changeAvatar", (Supplier<Response>) controller::changeAvatar));
    }
}
