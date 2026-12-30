package com.peach.email.core;

import com.peach.email.enums.MailFailureKind;

/**
 * 传输可用性校验结果。
 *
 * <p>用于在真正投递前提前发现主机不可达、凭据错误或加密方式不匹配，
 * 避免把配置问题拖到发送时才暴露。校验不发送任何邮件，因此不会产生投递副作用。</p>
 *
 * @param available 传输当前是否可用
 * @param failureKind 不可用时的失败阶段；可用时为 {@code null}
 * @param detail 脱敏后的说明，不得包含凭据或完整账号
 * @param durationMillis 校验耗时
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:10
 */
public record TransportStatus(boolean available, MailFailureKind failureKind,
                              String detail, long durationMillis) {

    /**
     * 创建可用结果。
     *
     * @param durationMillis 校验耗时
     * @return 可用状态
     */
    public static TransportStatus available(long durationMillis) {
        return new TransportStatus(true, null, "OK", durationMillis);
    }

    /**
     * 创建不可用结果。
     *
     * @param failureKind 失败阶段
     * @param detail 脱敏说明
     * @param durationMillis 校验耗时
     * @return 不可用状态
     */
    public static TransportStatus unavailable(MailFailureKind failureKind, String detail,
                                              long durationMillis) {
        return new TransportStatus(false,
                failureKind == null ? MailFailureKind.PERMANENT_BEFORE_SEND : failureKind,
                detail, durationMillis);
    }
}
