package com.peach.email.client;

import com.peach.email.constant.EmailConstant;
import com.peach.email.core.BatchSendResult;
import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.EmailTransport;
import com.peach.email.core.SendResult;
import com.peach.email.core.TransportStatus;
import com.peach.email.enums.MailFailureKind;
import com.peach.email.idempotency.IdempotencyStore;
import com.peach.email.retry.RetryPolicy;
import com.peach.email.router.ProviderRouter;
import com.peach.email.schedule.MailScheduler;

import jakarta.mail.MessagingException;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Semaphore;

/**
 * 根据提供商配置路由邮件，并在自动发送时执行幂等认领、重试与故障转移。
 *
 * <p>自动发送对同一幂等键先原子认领再调用外部 SMTP，只有确认未提交的临时故障才会重试或切换提供商；
 * 认证失败、参数错误和结果未知都立即终止，避免重复投递。</p>
 *
 * <p>指定提供商发送不经过重试、幂等与故障转移链。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 17:50
 */
@Slf4j
public class MailClient {

    /**
     * 自动发送邮件允许的最大并发数。
     */
    private static final int MAX_CONCURRENT_AUTO_SENDS = 256;

    /**
     * 单次重试等待上限，避免配置异常导致长时间阻塞。
     */
    private static final long MAX_RETRY_DELAY_MILLIS = 300_000L;

    private final ProviderRouter router;

    private final RetryPolicy retryPolicy;

    private final String defaultProvider;

    private final IdempotencyStore idempotencyStore;

    /**
     * 延迟投递调度器；为 {@code null} 时不支持定时发送。
     */
    private final MailScheduler scheduler;

    private final Semaphore sendPermits = new Semaphore(MAX_CONCURRENT_AUTO_SENDS);

    public MailClient(ProviderRouter router, IdempotencyStore idempotencyStore,
                      RetryPolicy retryPolicy, String defaultProvider) {
        this(router, idempotencyStore, retryPolicy, defaultProvider, null);
    }

    /**
     * 装配邮件发送与定时投递能力。
     *
     * @param router 发送路由
     * @param idempotencyStore 幂等存储
     * @param retryPolicy 重试策略
     * @param defaultProvider 默认提供商别名
     * @param scheduler 延迟投递调度器，允许为 {@code null}
     */
    public MailClient(ProviderRouter router, IdempotencyStore idempotencyStore,
                      RetryPolicy retryPolicy, String defaultProvider, MailScheduler scheduler) {
        this.router = Objects.requireNonNull(router, "router");
        this.idempotencyStore = Objects.requireNonNull(idempotencyStore, "idempotencyStore");
        this.retryPolicy = retryPolicy;
        this.defaultProvider = defaultProvider;
        this.scheduler = scheduler;
    }

    /**
     * 校验指定提供商当前是否可用，不发送任何邮件。
     *
     * <p>用于启动自检、健康检查或发送前预检。校验会真实建立连接并认证，
     * 因此有网络开销，不应在每封邮件发送前都调用。</p>
     *
     * @param providerName 提供商别名
     * @return 校验结果
     */
    public TransportStatus verify(String providerName) {
        EmailTransport transport = router.getTransport(providerName);
        EmailContext context = router.getContext(providerName);
        if (transport == null || context == null) {
            log.warn("Email provider not configured, provider={}", providerName);
            return TransportStatus.unavailable(MailFailureKind.PERMANENT_BEFORE_SEND,
                    "provider not configured: " + providerName, 0L);
        }
        return transport.verify(context);
    }
    /**
     * 校验默认提供商是否可用。
     *
     * @return 校验结果
     */
    public TransportStatus verifyDefault() {
        return verify(defaultProvider);
    }

    /**
     * 校验全部已注册提供商，按优先级顺序返回。
     *
     * @return 提供商别名到校验结果的有序映射
     */
    public Map<String, TransportStatus> verifyAll() {
        Map<String, TransportStatus> statuses = new LinkedHashMap<String, TransportStatus>();
        for (String name : router.orderByPriority(null)) {
            statuses.put(name, verify(name));
        }
        return statuses;
    }

    /**
     * 校验默认提供商，不可用时直接返回失败结果而不尝试投递。
     *
     * <p>用于快速失败：把配置或网络问题挡在投递之前，避免进入重试与故障转移链后
     * 才发现根本没有可用通道。校验通过后仍按正常自动发送流程投递，
     * 因此校验与投递之间仍可能发生故障，不能把校验通过当作投递成功。</p>
     *
     * @param message 邮件内容
     * @return 校验失败的永久失败结果，或正常投递结果
     */
    public SendResult verifyAndSendAuto(EmailMessage message) {
        TransportStatus status = verifyDefault();
        if (!status.available()) {
            log.warn("Email preflight check failed, provider={}, detail={}",
                    defaultProvider, status.detail());
            return new SendResult(defaultProvider, null, status.durationMillis(), false,
                    "Preflight check failed: " + status.detail(), status.failureKind());
        }
        return sendAuto(message);
    }

    /**
     * 指定提供商直接发送，不经过重试、幂等与故障转移。
     *
     * @param providerName 提供商别名
     * @param message 邮件内容
     * @return 投递回执
     * @throws IllegalStateException 提供商未注册时抛出
     */
    public SendResult send(String providerName, EmailMessage message) {
        Objects.requireNonNull(message, "message");
        EmailTransport transport = router.getTransport(providerName);
        EmailContext context = router.getContext(providerName);
        if (transport == null || context == null) {
            log.warn("Email provider not configured, provider={}", providerName);
            throw new IllegalStateException("provider not configured: " + providerName);
        }
        return transport.send(message, context);
    }

    /**
     * 逐收件人批量发送，每个收件人独立投递并各自记录结果。
     *
     * <p>用于个性化内容或需要单独送达回执的场景。收件人、抄送与密送会被合并去重后逐个投递，
     * 单个失败不影响其余收件人。同一份内容发给大量收件人时优先使用
     * {@link #sendAuto(EmailMessage)}，一次投递由服务端分发，成本更低。</p>
     *
     * @param message 邮件内容，收件人来自 to/cc/bcc
     * @param providerName 指定提供商；{@code null} 时按自动路由逐个发送
     * @return 逐收件人结果
     * @throws IllegalArgumentException 没有任何有效收件人时抛出
     */
    public BatchSendResult sendEach(EmailMessage message, String providerName) {
        Objects.requireNonNull(message, "message");
        List<String> recipients = message.allRecipients();
        if (recipients.isEmpty()) {
            throw new IllegalArgumentException("Email requires at least one recipient");
        }
        List<BatchSendResult.RecipientResult> results = new ArrayList<BatchSendResult.RecipientResult>(recipients.size());
        for (String recipient : recipients) {
            EmailMessage single = message.toBuilder()
                    .to(recipient)
                    .cc(List.of())
                    .bcc(List.of())
                    .build();
            SendResult result = providerName == null
                    ? sendAuto(single)
                    : send(providerName, single);
            results.add(new BatchSendResult.RecipientResult(recipient, result));
        }
        return new BatchSendResult(recipients.size(), List.copyOf(results));
    }

    /**
     * 在指定延迟后自动发送，返回调度回执而非投递结果。
     *
     * <p>延迟到达时才执行投递，因此本方法无法返回 {@link SendResult}；真正的投递结果
     * 由调用方通过业务状态或日志核对。同一 taskId 重复调度会替换前一个任务。</p>
     *
     * @param taskId 任务标识，用于取消与排查
     * @param message 邮件内容
     * @param delay 延迟时长，必须为正
     * @throws IllegalStateException 未装配调度器时抛出
     * @throws IllegalArgumentException 延迟非正时抛出
     */
    public void sendAutoLater(String taskId, EmailMessage message, Duration delay) {
        Objects.requireNonNull(message, "message");
        if (scheduler == null) {
            throw new IllegalStateException("Email scheduling requires a MailScheduler bean");
        }
        if (delay == null || delay.isNegative() || delay.isZero()) {
            throw new IllegalArgumentException("Email schedule delay must be positive");
        }
        scheduler.schedule(taskId, delay, () -> sendAuto(message));
        log.info("Email scheduled, taskId={}, delayMillis={}, provider={}",
                taskId, delay.toMillis(), defaultProvider);
    }

    /**
     * 在指定延迟后由指定提供商发送。
     *
     * @param taskId 任务标识，用于取消与排查
     * @param providerName 提供商别名
     * @param message 邮件内容
     * @param delay 延迟时长，必须为正
     * @throws IllegalStateException 未装配调度器时抛出
     * @throws IllegalArgumentException 延迟非正时抛出
     */
    public void sendLater(String taskId, String providerName, EmailMessage message, Duration delay) {
        Objects.requireNonNull(message, "message");
        if (scheduler == null) {
            throw new IllegalStateException("Email scheduling requires a MailScheduler bean");
        }
        if (delay == null || delay.isNegative() || delay.isZero()) {
            throw new IllegalArgumentException("Email schedule delay must be positive");
        }
        scheduler.schedule(taskId, delay, () -> send(providerName, message));
        log.info("Email scheduled, taskId={}, delayMillis={}, provider={}",
                taskId, delay.toMillis(), providerName);
    }

    /**
     * 取消尚未执行的定时发送任务。
     *
     * @param taskId 任务标识
     * @return 成功取消返回 {@code true}；已执行或不存在返回 {@code false}
     */
    public boolean cancelScheduled(String taskId) {
        return scheduler != null && scheduler.cancel(taskId);
    }

    /**
     * 获取当前待执行的定时发送任务数量。
     *
     * @return 待执行任务数量；未装配调度器时返回 0
     */
    public int pendingScheduledCount() {
        return scheduler == null ? 0 : scheduler.pendingCount();
    }

    /**
     * 自动选择提供商发送，对同一幂等键先认领再调用外部 SMTP。
     *
     * @param message 邮件请求
     * @return 成功结果，或携带明确失败阶段的结果
     */
    public SendResult sendAuto(EmailMessage message) {
        Objects.requireNonNull(message, "message");
        if (!sendPermits.tryAcquire()) {
            return new SendResult(defaultProvider, null, EmailConstant.DEFAULT_DURATION_MILLIS,
                    false, "Email send concurrency limit reached",
                    MailFailureKind.PERMANENT_BEFORE_SEND);
        }
        try {
            String key = normalizeKey(message.getIdempotencyKey());
            if (key == null) {
                return routeAndSend(message);
            }
            if (idempotencyStore.exists(key)) {
                return alreadySent();
            }
            String claimToken = idempotencyStore.tryClaim(key);
            if (claimToken == null) {
                return idempotencyStore.exists(key) ? alreadySent()
                        : new SendResult(defaultProvider, null, EmailConstant.DEFAULT_DURATION_MILLIS,
                        false, "Email idempotency key is in flight or delivery is unresolved",
                        MailFailureKind.DELIVERY_UNKNOWN);
            }
            return sendWithClaim(message, key, claimToken);
        } finally {
            sendPermits.release();
        }
    }

    /**
     * 持有幂等令牌时投递并按结果落状态。
     *
     * @param message 消息内容
     * @param key 业务键
     * @param claimToken 认领令牌
     * @return 认领后的投递结果
     */
    private SendResult sendWithClaim(EmailMessage message, String key, String claimToken) {
        boolean completed = false;
        try {
            SendResult result = routeAndSend(message);
            if (result.isSuccess()) {
                idempotencyStore.markSent(key, claimToken, result);
            } else if (result.getFailureKind() == MailFailureKind.DELIVERY_UNKNOWN) {
                idempotencyStore.markUnknown(key, claimToken);
            } else {
                idempotencyStore.releaseClaim(key, claimToken);
            }
            completed = true;
            return result;
        } finally {
            if (!completed) {
                // 任何未能完成状态提交的异常都按结果未知保护，避免自动二次发送。
                idempotencyStore.markUnknown(key, claimToken);
            }
        }
    }

    /**
     * 构造幂等键已完成的回执。
     *
     * @return 表示此前已成功投递的结果
     */
    private SendResult alreadySent() {
        return SendResult.success(defaultProvider, null, EmailConstant.DEFAULT_DURATION_MILLIS);
    }

    /**
     * 按默认提供商优先、其余按优先级的顺序尝试投递。
     *
     * <p>默认提供商被显式提到首位且不参与后续优先级重排，否则配置的默认值会被其他提供商的
     * 优先级覆盖。只有连接阶段明确未提交的临时故障才继续尝试下一个提供商。</p>
     *
     * @param message 邮件内容
     * @return 首个成功结果或终止性失败结果
     */
    private SendResult routeAndSend(EmailMessage message) {
        List<String> ordered = orderCandidates();
        long start = System.currentTimeMillis();
        if (ordered.isEmpty()) {
            log.warn("No usable email provider registered, defaultProvider={}", defaultProvider);
            return new SendResult(defaultProvider, null, System.currentTimeMillis() - start,
                    false, "No email provider is configured with credentials",
                    MailFailureKind.PERMANENT_BEFORE_SEND);
        }
        for (String name : ordered) {
            EmailTransport transport = router.getTransport(name);
            EmailContext context = router.getContext(name);
            SendResult result = sendWithRetry(transport, context, message);
            if (result.isSuccess()) {
                return SendResult.success(name, result.getMessageId(),
                        System.currentTimeMillis() - start);
            }
            if (result.getFailureKind() != MailFailureKind.RETRYABLE_BEFORE_SEND) {
                return new SendResult(name, null, System.currentTimeMillis() - start, false,
                        "SMTP delivery not confirmed; no automatic retry", result.getFailureKind());
            }
        }
        return new SendResult(defaultProvider, null, System.currentTimeMillis() - start,
                false, "No SMTP provider could deliver the message before submission",
                MailFailureKind.RETRYABLE_BEFORE_SEND);
    }

    /**
     * 生成候选顺序：默认提供商固定优先，其余按优先级升序。
     *
     * @return 可尝试的提供商名称，无重复
     */
    private List<String> orderCandidates() {
        List<String> remaining = new ArrayList<String>(router.getProviderNames());
        List<String> ordered = new ArrayList<String>(remaining.size());
        if (defaultProvider != null && remaining.remove(defaultProvider)) {
            ordered.add(defaultProvider);
        }
        for (String name : router.orderByPriority(remaining)) {
            if (!ordered.contains(name)) {
                ordered.add(name);
            }
        }
        return ordered;
    }

    /**
     * 仅在明确未提交邮件的可重试故障后重试，最大退避时间为五分钟。
     *
     * @param transport 实际发送提供商
     * @param context SMTP 连接参数
     * @param message 邮件
     * @return 发送结果
     */
    private SendResult sendWithRetry(EmailTransport transport, EmailContext context,
                                     EmailMessage message) {
        int maximumAttempts = retryPolicy == null ? 1 : Math.max(1, retryPolicy.getMaxAttempts());
        for (int attempt = 1; attempt <= maximumAttempts; attempt++) {
            SendResult result;
            try {
                result = transport.send(message, context);
            } catch (RuntimeException exception) {
                // 第三方 Transport 未返回阶段信息时不能推断邮件未发送。
                return new SendResult(transport.getName(), null, EmailConstant.DEFAULT_DURATION_MILLIS,
                        false, exception.getClass().getSimpleName(), MailFailureKind.DELIVERY_UNKNOWN);
            }
            if (result == null) {
                return new SendResult(transport.getName(), null, EmailConstant.DEFAULT_DURATION_MILLIS,
                        false, "Null SMTP result", MailFailureKind.DELIVERY_UNKNOWN);
            }
            if (result.isSuccess() || result.getFailureKind() != MailFailureKind.RETRYABLE_BEFORE_SEND) {
                return result;
            }
            if (retryPolicy == null || attempt >= maximumAttempts
                    || !retryPolicy.isRetryable(new MessagingException("SMTP connection failed before send"))) {
                return result;
            }
            long delay = Math.clamp(retryPolicy.computeDelayMillis(attempt), 0L, MAX_RETRY_DELAY_MILLIS);
            try {
                Thread.sleep(delay);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("SMTP retry interrupted", exception);
            }
        }
        throw new IllegalStateException("SMTP retry control flow exhausted");
    }

    /**
     * 规范化幂等键，空白视为未提供。
     *
     * @param key 原始幂等键
     * @return 去除首尾空白后的键；空白时返回 {@code null}
     */
    private static String normalizeKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        return key.trim();
    }
}
