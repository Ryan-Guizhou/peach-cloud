package com.peach.email.core;

/**
 * 传输接口：定义具体提供商的发送实现（如 SMTP 或云 API）。
 *
 * <p>实现方只需提供 {@link #getName()} 与 {@link #send(EmailMessage, EmailContext)}。
 * {@link #verify(EmailContext)} 提供默认实现，返回"未校验"而非"可用"，
 * 这样第三方传输即使没有实现主动探测也不会被误判为健康。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:44
 */
public interface EmailTransport {

    /**
     * 获取邮件发送提供商名称。
     *
     * @return 提供商别名
     */
    String getName();

    /**
     * 发送邮件。
     *
     * @param emailMessage 业务邮件模型
     * @param emailContext 传输上下文
     * @return 投递回执
     */
    SendResult send(EmailMessage emailMessage, EmailContext emailContext);

    /**
     * 提前校验传输是否可用，用于快速失败。
     *
     * <p>实现应只建立连接并完成认证后立即断开，不发送任何邮件。校验结果只代表
     * 校验瞬间的连通性与凭据有效性，不能替代实际投递结果，也不应被缓存后长期信任。</p>
     *
     * <p>默认实现返回可用但不做探测：接口新增方法必须保持向后兼容，
     * 已存在的第三方传输无需修改即可继续工作。需要真实探测的实现覆盖本方法。</p>
     *
     * @param emailContext 传输上下文
     * @return 校验结果
     */
    default TransportStatus verify(EmailContext emailContext) {
        return TransportStatus.available(0L);
    }
}
