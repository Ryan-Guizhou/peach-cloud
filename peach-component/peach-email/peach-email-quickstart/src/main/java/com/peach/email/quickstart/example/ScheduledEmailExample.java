package com.peach.email.quickstart.example;

import com.peach.email.core.EmailMessage;
import com.peach.email.core.SendResult;
import com.peach.email.enums.MailPriority;
import com.peach.email.service.MailClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 定时发送、优先级与已读回执示例。
 *
 * <p>定时发送返回的是调度回执而不是投递结果：延迟到达时才真正投递，
 * 因此真正的结果需要业务状态或日志核对。默认调度器为进程内实现，
 * 应用重启后未执行的任务会丢失。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:10
 */
@Slf4j
@Service
public class ScheduledEmailExample {

    private final MailClient mailClient;
    private final String from;
    private final String to;

    /**
     * 注入定时发送示例依赖。
     *
     * @param mailClient 邮件发送服务
     * @param from 发件人
     * @param to 收件人
     */
    public ScheduledEmailExample(MailClient mailClient,
                                 @Value("${quickstart.email.demo.from}") String from,
                                 @Value("${quickstart.email.demo.to}") String to) {
        this.mailClient = mailClient;
        this.from = from;
        this.to = to;
    }

    /**
     * 在指定延迟后发送一封高优先级邮件，并请求已读回执。
     *
     * @param taskId 任务标识，用于取消
     * @param delay 延迟时长
     * @return 调度后的待执行任务数量
     */
    public int scheduleHighPriority(String taskId, Duration delay) {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .subject("Scheduled notice")
                .text("This mail was scheduled in advance.")
                .priority(MailPriority.HIGH)
                .requestReadReceipt(true)
                .idempotencyKey("qs:email:scheduled:" + UUID.randomUUID())
                .build();
        mailClient.sendAutoLater(taskId, message, delay);
        int pending = mailClient.pendingScheduledCount();
        log.info("scheduled taskId={}, delayMillis={}, pending={}",
                taskId, delay.toMillis(), pending);
        return pending;
    }

    /**
     * 取消尚未执行的定时任务。
     *
     * @param taskId 任务标识
     * @return 成功取消返回 {@code true}
     */
    public boolean cancel(String taskId) {
        boolean cancelled = mailClient.cancelScheduled(taskId);
        log.info("cancel taskId={}, cancelled={}", taskId, cancelled);
        return cancelled;
    }

    /**
     * 先校验通道可用再发送，把配置问题挡在投递之前。
     *
     * @return 投递结果；校验失败时为永久失败
     */
    public SendResult verifyThenSend() {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .subject("Preflight notice")
                .text("This mail is sent after a preflight check.")
                .build();
        SendResult result = mailClient.verifyAndSendAuto(message);
        log.info("verifyThenSend success={}, phase={}", result.isSuccess(), result.getFailureKind());
        return result;
    }
}
