package com.peach.email.quickstart.example;

import com.peach.email.core.EmailMessage;
import com.peach.email.core.InlineResource;
import com.peach.email.core.SendResult;
import com.peach.email.service.EmailSendService;
import com.peach.email.template.TemplateManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 模板解析、HTML 转义和 CID 内嵌资源的真实 SMTP 接入示例。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Service
public class TemplateEmailExample {

    private final TemplateManager templates;
    private final EmailSendService sender;
    private final String from;
    private final String to;

    /**
     * 注入模板渲染与发送依赖。
     *
     * @param templates 模板集合
     * @param sender 发送方
     * @param from 来源地址
     * @param to 目标地址
     */
    public TemplateEmailExample(TemplateManager templates, EmailSendService sender,
                               @Value("${quickstart.email.demo.from}") String from,
                               @Value("${quickstart.email.demo.to}") String to) {
        this.templates = templates;
        this.sender = sender;
        this.from = from;
        this.to = to;
    }

    /**
     * 使用稳定通知标识发送模板邮件；失败分类交给调用方决定补偿。
     *
     * @param notificationId 稳定业务通知标识
     * @param displayName 展示名，模板按 HTML 上下文转义
     * @return 发送结果，成功不表示收件人已阅读
     */
    public SendResult send(String notificationId, String displayName) {
        if (notificationId == null || notificationId.isBlank() || notificationId.length() > 128) {
            throw new IllegalArgumentException("Notification id must contain 1 to 128 characters");
        }
        String name = displayName == null || displayName.isBlank() ? "Peach" : displayName;
        String html = templates.renderById("quickstart-notice", Map.of("name", name));
        InlineResource resource = new InlineResource("guide", "text/plain",
                "Peach quickstart".getBytes(StandardCharsets.UTF_8), null);
        return sender.sendAuto(EmailMessage.builder()
                .from(from).to(List.of(to)).subject("Peach notice")
                .text("A Peach notification is available.").html(html)
                .inlineResources(List.of(resource))
                .idempotencyKey("quickstart:notice:" + notificationId).build());
    }
}
