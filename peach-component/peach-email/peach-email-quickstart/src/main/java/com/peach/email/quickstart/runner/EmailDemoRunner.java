package com.peach.email.quickstart.runner;

import com.peach.email.core.BatchSendResult;
import com.peach.email.core.SendResult;
import com.peach.email.core.TransportStatus;
import com.peach.email.quickstart.example.AttachmentEmailExample;
import com.peach.email.quickstart.example.BatchEmailExample;
import com.peach.email.quickstart.example.HtmlEmailExample;
import com.peach.email.quickstart.example.IdempotentSendExample;
import com.peach.email.quickstart.example.ScheduledEmailExample;
import com.peach.email.quickstart.example.TemplateEmailExample;
import com.peach.email.quickstart.example.VerifyEmailExample;
import com.peach.email.quickstart.example.WelcomeEmailExample;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 真实邮件发送入口；显式开启后按配置执行一次发送场景。
 *
 * <p>发送失败时输出失败阶段与排查方向后以非零状态退出，便于本地验证时直接看出是
 * 凭据、网络还是加密方式的问题。</p>
 *
 * <p>可用场景：{@code verify}、{@code verify-send}、{@code text-html}、{@code html}、
 * {@code plain}、{@code attachment}、{@code attachment-multi}、{@code attachment-file}、
 * {@code template}、{@code idempotent}、{@code cc}、{@code bcc}、{@code batch}、
 * {@code broadcast}、{@code schedule}。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "quickstart.email.demo", name = "enabled", havingValue = "true")
public class EmailDemoRunner implements ApplicationRunner {

    private final WelcomeEmailExample welcome;
    private final HtmlEmailExample html;
    private final AttachmentEmailExample attachments;
    private final TemplateEmailExample templates;
    private final IdempotentSendExample idempotency;
    private final BatchEmailExample batch;
    private final ScheduledEmailExample scheduled;
    private final VerifyEmailExample verify;
    private final String scenario;
    private final String notificationId;
    private final String displayName;
    private final String provider;
    private final String to;
    private final String attachmentFile;
    private final long scheduleDelayMillis;

    /**
     * 组合启动时运行的邮件示例。
     *
     * @param welcome 欢迎邮件示例
     * @param html HTML 邮件示例
     * @param attachments 附件示例
     * @param templates 模板集合
     * @param idempotency 幂等示例
     * @param batch 批量示例
     * @param scheduled 定时示例
     * @param verify 校验示例
     * @param scenario 演示场景
     * @param notificationId 通知标识
     * @param displayName 展示名称
     * @param provider 提供商别名
     * @param to 主收件人
     * @param attachmentFile 文件附件场景使用的本地路径
     * @param scheduleDelayMillis 定时场景的延迟毫秒
     */
    public EmailDemoRunner(WelcomeEmailExample welcome, HtmlEmailExample html,
                           AttachmentEmailExample attachments, TemplateEmailExample templates,
                           IdempotentSendExample idempotency, BatchEmailExample batch,
                           ScheduledEmailExample scheduled, VerifyEmailExample verify,
                           @Value("${quickstart.email.demo.scenario:html}") String scenario,
                           @Value("${quickstart.email.demo.notification-id:local-check-1}") String notificationId,
                           @Value("${quickstart.email.demo.display-name:Peach}") String displayName,
                           @Value("${quickstart.email.demo.provider}") String provider,
                           @Value("${quickstart.email.demo.to}") String to,
                           @Value("${quickstart.email.demo.attachment-file:}") String attachmentFile,
                           @Value("${quickstart.email.demo.schedule-delay-millis:2000}") long scheduleDelayMillis) {
        this.welcome = welcome;
        this.html = html;
        this.attachments = attachments;
        this.templates = templates;
        this.idempotency = idempotency;
        this.batch = batch;
        this.scheduled = scheduled;
        this.verify = verify;
        this.scenario = scenario;
        this.notificationId = notificationId;
        this.displayName = displayName;
        this.provider = provider;
        this.to = to;
        this.attachmentFile = attachmentFile;
        this.scheduleDelayMillis = scheduleDelayMillis;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        switch (scenario) {
            case "verify" -> requireAvailable(verify.verify(provider));
            case "verify-send" -> requireSuccess(scheduled.verifyThenSend());
            case "text-html" -> requireSuccess(welcome.sendWelcome(displayName));
            case "html" -> requireSuccess(html.sendRichHtml(displayName));
            case "plain" -> requireSuccess(html.sendPlainText());
            case "attachment" -> requireSuccess(attachments.sendTextAttachment());
            case "attachment-multi" -> requireSuccess(attachments.sendMultipleAttachments());
            case "attachment-file" -> requireSuccess(attachments.sendFromFile(requireAttachmentFile()));
            case "template" -> requireSuccess(templates.send(notificationId, displayName));
            case "idempotent" -> idempotency.sendTwice(notificationId).forEach(this::requireSuccess);
            case "cc" -> requireSuccess(batch.sendCcOnly());
            case "bcc" -> requireSuccess(batch.sendWithCcAndBcc());
            case "batch" -> requireBatch(batch.sendEach(List.of(to)));
            case "broadcast" -> requireSuccess(batch.sendToMany(List.of(to)));
            case "schedule" -> runScheduled();
            default -> throw new IllegalArgumentException("Unknown email scenario: " + scenario);
        }
        log.info("Email scenario completed, scenario={}", scenario);
    }

    /**
     * 读取文件附件场景所需的本地路径，未配置时明确失败。
     *
     * @return 本地文件路径
     * @throws IllegalStateException 未配置路径时抛出
     */
    private String requireAttachmentFile() {
        if (attachmentFile == null || attachmentFile.isBlank()) {
            throw new IllegalStateException(
                    "Scenario attachment-file requires quickstart.email.demo.attachment-file");
        }
        return attachmentFile;
    }

    /**
     * 执行定时发送并等待其真正投递，便于本地观察完整流程。
     *
     * @throws InterruptedException 等待被中断时抛出
     */
    private void runScheduled() throws InterruptedException {
        int pending = scheduled.scheduleHighPriority(notificationId,
                Duration.ofMillis(scheduleDelayMillis));
        log.info("Scheduled email pending={}, waiting {} ms", pending, scheduleDelayMillis);
        Thread.sleep(scheduleDelayMillis + 1000L);
        log.info("Scheduled email should be delivered, remaining={}",
                scheduled.cancel(notificationId));
    }

    /**
     * 检查通道校验结果，不可用时给出排查方向。
     *
     * @param status 校验结果
     * @throws IllegalStateException 通道不可用时抛出
     */
    private void requireAvailable(TransportStatus status) {
        if (status.available()) {
            log.info("Provider is available, costMillis={}", status.durationMillis());
            return;
        }
        log.error("Provider is unavailable, phase={}, detail={}",
                status.failureKind(), status.detail());
        throw new IllegalStateException("Quickstart email verify failed: " + status.failureKind());
    }

    /**
     * 检查批量发送结果，任一收件人失败即视为失败。
     *
     * @param result 批量结果
     * @throws IllegalStateException 存在失败收件人时抛出
     */
    private void requireBatch(BatchSendResult result) {
        if (result.allSucceeded()) {
            log.info("Batch delivered, total={}", result.total());
            return;
        }
        result.failures().forEach(item -> log.error(
                "recipient failed, recipient={}, phase={}",
                item.recipient(), item.result().getFailureKind()));
        throw new IllegalStateException("Quickstart batch email failed: "
                + result.failureCount() + "/" + result.total());
    }

    /**
     * 检查示例邮件的实际投递结果，失败时给出排查方向。
     *
     * @param result 执行结果
     * @throws IllegalStateException 投递未成功时抛出
     */
    private void requireSuccess(SendResult result) {
        if (result.isSuccess()) {
            log.info("Email delivered, provider={}, messageId={}",
                    result.getProvider(), result.getMessageId());
            return;
        }
        log.error("Email not delivered, provider={}, phase={}, hint={}",
                result.getProvider(), result.getFailureKind(), hint(result));
        throw new IllegalStateException("Quickstart email failed: " + result.getFailureKind());
    }

    /**
     * 按失败阶段给出本机验证时最可能的排查方向。
     *
     * @param result 失败结果
     * @return 排查提示
     */
    private String hint(SendResult result) {
        return switch (result.getFailureKind()) {
            case PERMANENT_BEFORE_SEND -> "检查 username/password 是否为授权码，以及 provider 是否已注册";
            case RETRYABLE_BEFORE_SEND -> "检查网络是否可达 SMTP 主机，或端口 465 是否被防火墙拦截";
            case DELIVERY_UNKNOWN -> "服务器是否已接收无法确认，勿直接重发，先核对发件箱";
        };
    }
}
