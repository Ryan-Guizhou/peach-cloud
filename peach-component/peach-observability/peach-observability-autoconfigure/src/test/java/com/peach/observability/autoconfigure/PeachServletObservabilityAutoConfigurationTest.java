package com.peach.observability.autoconfigure;

import com.peach.observability.web.RequestIdServletFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Servlet 请求 ID 自动装配开关测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 00:00
 */
class PeachServletObservabilityAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    PeachObservabilityAutoConfiguration.class,
                    PeachServletObservabilityAutoConfiguration.class));

    /**
     * 验证关闭请求标识时不注册过滤器。
     */
    @Test
    void shouldNotRegisterServletFilterWhenRequestIdDisabled() {
        contextRunner.withPropertyValues("peach.observability.request-id.enabled=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(RequestIdServletFilter.class);
                    assertThat(context).doesNotHaveBean("peachRequestIdServletFilterRegistration");
                });
    }

    /**
     * 验证启用后注册请求标识过滤器。
     */
    @Test
    void shouldRegisterServletFilterWhenEnabled() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(RequestIdServletFilter.class);
            assertThat(context).hasBean("peachRequestIdServletFilterRegistration");
        });
    }
}
