package com.peach.email.quickstart.runner;

import com.peach.email.core.SendResult;
import com.peach.email.quickstart.example.AttachmentEmailExample;
import com.peach.email.quickstart.example.IdempotentSendExample;
import com.peach.email.quickstart.example.TemplateEmailExample;
import com.peach.email.quickstart.example.WelcomeEmailExample;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 真实邮件发送入口；显式开启后使用 Nacos 指定的发送者、收件人和 Provider。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "quickstart.email.demo", name = "enabled", havingValue = "true")
public class EmailDemoRunner implements ApplicationRunner {
    private final WelcomeEmailExample welcome;
    private final AttachmentEmailExample attachments;
    private final TemplateEmailExample templates;
    private final IdempotentSendExample idempotency;
    private final String scenario;
    private final String notificationId;
    private final String displayName;

    public EmailDemoRunner(WelcomeEmailExample welcome, AttachmentEmailExample attachments,
                           TemplateEmailExample templates, IdempotentSendExample idempotency,
                           @Value("${quickstart.email.demo.scenario:template}") String scenario,
                           @Value("${quickstart.email.demo.notification-id}") String notificationId,
                           @Value("${quickstart.email.demo.display-name:Peach}") String displayName) {
        this.welcome = welcome;
        this.attachments = attachments;
        this.templates = templates;
        this.idempotency = idempotency;
        this.scenario = scenario;
        this.notificationId = notificationId;
        this.displayName = displayName;
    }

    @Override
    public void run(ApplicationArguments args) {
        switch (scenario) {
            case "text-html" -> requireSuccess(welcome.sendWelcome(displayName));
            case "attachment" -> requireSuccess(attachments.sendGuide());
            case "template" -> requireSuccess(templates.send(notificationId, displayName));
            case "idempotent" -> idempotency.sendTwice(notificationId).forEach(this::requireSuccess);
            default -> throw new IllegalArgumentException("Unknown email scenario: " + scenario);
        }
        log.info("Email scenario completed, scenario={}", scenario);
    }

    private void requireSuccess(SendResult result) {
        if (!result.isSuccess()) {
            throw new IllegalStateException("Quickstart email failed: " + result.getFailureKind());
        }
    }
}
