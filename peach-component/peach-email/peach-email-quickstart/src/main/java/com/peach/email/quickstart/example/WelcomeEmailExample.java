package com.peach.email.quickstart.example;

import com.peach.email.core.EmailMessage;
import com.peach.email.core.SendResult;
import com.peach.email.service.EmailSendService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * 指定 Provider 发送欢迎邮件：同时携带纯文本降级正文与 HTML。
 *
 * 模板邮件见 TemplateEmailExample；发送入口不会自动渲染模板。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:10
 */
@Slf4j
@Service
public class WelcomeEmailExample {

    private final EmailSendService emailSendService;
    private final String provider;
    private final String from;
    private final String to;

    /**
     * 为欢迎邮件示例配置发送入口。
     *
     * @param emailSendService 邮件发送服务
     * @param from 来源地址
     * @param to 目标地址
     * @param provider 服务提供者
     */
    public WelcomeEmailExample(EmailSendService emailSendService,
                               @Value("${quickstart.email.demo.from}") String from,
                               @Value("${quickstart.email.demo.to}") String to,
                               @Value("${quickstart.email.demo.provider}") String provider) {
        this.emailSendService = emailSendService;
        this.provider = provider;
        this.from = from;
        this.to = to;
    }

    /**
     * 通过 {@link EmailSendService#send(String, EmailMessage)} 指定配置的 Provider 发送。
     *
     * @param displayName 展示名，仅用于固定演示文案
     * @return 发送结果
     */
    public SendResult sendWelcome(String displayName) {
        String name = displayName == null || displayName.isBlank() ? "Peach" : displayName;
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .subject("Welcome to Peach")
                .text("Welcome, " + name + ".")
                .html("<p>Welcome to Peach.</p>")
                .idempotencyKey("qs:email:welcome:" + UUID.randomUUID())
                .build();
        SendResult result = emailSendService.send(provider, message);
        log.info("welcome send, success={}, provider={}", result.isSuccess(), result.getProvider());
        return result;
    }
}
