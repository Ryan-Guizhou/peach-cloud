package com.peach.email.quickstart.config;

import com.peach.email.core.EmailTransport;
import com.peach.email.smtp.SmtpTransport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 自定义传输扩展示例：以 Spring Bean 注册一个别名与内置服务商不同的传输实现。
 *
 * <p>传输实现必须能按名称匹配到同名提供商配置，才能获得主机与凭据。
 * 本示例复用内置 SMTP 实现，仅演示扩展点的装配方式；接入云厂商 API 直发时，
 * 实现 {@link EmailTransport} 即可，无需改动自动配置。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:00
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "quickstart.email.custom", name = "enabled", havingValue = "true")
public class QuickstartTransportConfiguration {

    /**
     * 注册名为 {@code quickstart-smtp} 的自定义传输实现。
     *
     * @return 自定义传输实现
     */
    @Bean
    public EmailTransport quickstartSmtpTransport() {
        return new SmtpTransport("quickstart-smtp");
    }
}
