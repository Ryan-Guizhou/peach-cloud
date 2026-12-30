package com.peach.email.core;

import com.peach.email.enums.MailFailureKind;

/**
 * 邮件发送结果。
 *
 * <p>失败结果必须显式携带所处投递阶段，用于区分"可以重试"、"不要重试"和"结果未知"。
 * 未提供阶段时按结果未知处理，避免把不确定状态误判为未发送而触发重复投递。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:13
 */
public class SendResult {

    /**
     * 实际使用的提供商名称。
     */
    private final String provider;

    /**
     * 邮件的 Message-ID，可能由服务器生成。
     */
    private final String messageId;

    /**
     * 整体耗时（毫秒）。
     */
    private final long durationMillis;

    /**
     * 是否发送成功。
     */
    private final boolean success;

    /**
     * 错误信息（失败时非空）。
     */
    private final String error;

    /**
     * 失败结果所处的外部投递边界；成功时为 {@code null}。
     */
    private final MailFailureKind failureKind;

    /**
     * 创建确认成功的发送结果。
     *
     * @param provider 发送提供商
     * @param messageId 邮件 ID，允许为空
     * @param durationMillis 耗时
     * @return 成功结果
     */
    public static SendResult success(String provider, String messageId, long durationMillis) {
        return new SendResult(provider, messageId, durationMillis, true, null, null);
    }

    /**
     * 创建发送结果。
     *
     * @param provider 发送提供商
     * @param messageId 邮件 ID，允许为空
     * @param durationMillis 耗时
     * @param success 是否确认成功
     * @param error 脱敏错误信息，成功时允许为空
     * @param failureKind 失败阶段；成功时忽略，失败时为 {@code null} 按结果未知处理
     */
    public SendResult(String provider, String messageId, long durationMillis, boolean success,
                      String error, MailFailureKind failureKind) {
        this.provider = provider;
        this.messageId = messageId;
        this.durationMillis = durationMillis;
        this.success = success;
        this.error = error;
        this.failureKind = success ? null
                : failureKind == null ? MailFailureKind.DELIVERY_UNKNOWN : failureKind;
    }

    /**
     * 获取失败阶段。
     *
     * @return 失败阶段；成功时返回 {@code null}
     */
    public MailFailureKind getFailureKind() {
        return failureKind;
    }

    public String getProvider() {
        return provider;
    }

    public String getMessageId() {
        return messageId;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getError() {
        return error;
    }
}
