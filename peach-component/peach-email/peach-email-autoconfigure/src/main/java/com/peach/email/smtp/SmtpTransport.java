package com.peach.email.smtp;

import com.peach.email.build.MimeMessageBuilder;
import com.peach.email.constant.EmailConstant;
import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.EmailTransport;
import com.peach.email.core.SendResult;
import com.peach.email.core.TransportStatus;
import com.peach.email.enums.MailFailureKind;

import jakarta.mail.Address;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Properties;

/**
 * 基于 SMTP 的通用传输实现。
 *
 * <p>所有内置服务商共用同一实现，差异只来自 {@link EmailContext} 的主机、端口与加密方式。
 * 每次发送独占一条连接并在结束时关闭，不跨线程复用连接，避免共享可变状态。</p>
 *
 * <p>失败按投递边界分类：连接阶段失败可安全重试，认证失败不重试，
 * 已开始投递后的异常无法确认服务端是否接收，归为结果未知。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:47
 */
@Slf4j
public class SmtpTransport implements EmailTransport {

    private final String name;

    /**
     * 以提供商别名创建传输实例。
     *
     * @param name 提供商别名，用于日志与结果归属
     */
    public SmtpTransport(String name) {
        this.name = name;
    }

    /**
     * 获取传输实例对应的提供商名称。
     *
     * @return 提供商别名
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * 通过 SMTP 投递邮件。
     *
     * @param emailMessage 待发邮件
     * @param context 连接参数与凭据
     * @return 投递回执；失败时携带所处投递阶段
     */
    @Override
    public SendResult send(EmailMessage emailMessage, EmailContext context) {
        long start = System.currentTimeMillis();
        boolean connectionAttempted = false;
        boolean submissionAttempted = false;
        try {
            Session session = Session.getInstance(buildProperties(context));
            MimeMessage mime = MimeMessageBuilder.build(session, emailMessage);
            // 密送不出现在任何可见头部，必须由信封收件人投递。
            Address[] recipients = buildEnvelopeRecipients(emailMessage);
            connectionAttempted = true;
            try (Transport transport = session.getTransport("smtp")) {
                transport.connect(context.getHost(), context.getPort(),
                        context.getUsername(), context.getPassword());
                submissionAttempted = true;
                transport.sendMessage(mime, recipients);
            }
            return SendResult.success(name, mime.getMessageID(),
                    System.currentTimeMillis() - start);
        } catch (Exception exception) {
            MailFailureKind kind = classify(exception, connectionAttempted, submissionAttempted);
            log.warn("SMTP delivery failed, provider={}, phase={}", name, kind, exception);
            return new SendResult(name, null, System.currentTimeMillis() - start,
                    false, exception.getClass().getSimpleName(), kind);
        }
    }

    /**
     * 校验 SMTP 连通性与凭据有效性。
     *
     * <p>只建立连接并完成认证后立即关闭，不提交任何邮件，因此不会产生投递副作用。
     * 校验使用与真实发送完全相同的会话属性，确保加密方式与证书校验行为一致。</p>
     *
     * @param context 连接参数与凭据
     * @return 校验结果；失败时携带所处阶段与脱敏原因
     */
    @Override
    public TransportStatus verify(EmailContext context) {
        long start = System.currentTimeMillis();
        try {
            Session session = Session.getInstance(buildProperties(context));
            try (Transport transport = session.getTransport("smtp")) {
                transport.connect(context.getHost(), context.getPort(),
                        context.getUsername(), context.getPassword());
            }
            return TransportStatus.available(System.currentTimeMillis() - start);
        } catch (AuthenticationFailedException exception) {
            log.warn("SMTP verify failed, provider={}, cause=AuthenticationFailed", name, exception);
            return TransportStatus.unavailable(MailFailureKind.PERMANENT_BEFORE_SEND,
                    "Authentication failed", System.currentTimeMillis() - start);
        } catch (MessagingException exception) {
            log.warn("SMTP verify failed, provider={}", name, exception);
            return TransportStatus.unavailable(MailFailureKind.RETRYABLE_BEFORE_SEND,
                    exception.getClass().getSimpleName(), System.currentTimeMillis() - start);
        } catch (RuntimeException exception) {
            log.warn("SMTP verify failed, provider={}", name, exception);
            return TransportStatus.unavailable(MailFailureKind.PERMANENT_BEFORE_SEND,
                    exception.getClass().getSimpleName(), System.currentTimeMillis() - start);
        }
    }

    /**
     * 构造 SMTP 信封收件人，包含收件人、抄送与密送。
     *
     * @param message 邮件内容
     * @return 去重后的信封收件人
     * @throws MessagingException 没有任何有效收件人时抛出
     */
    private Address[] buildEnvelopeRecipients(EmailMessage message)
            throws MessagingException {
        List<String> recipients = message.allRecipients();
        if (recipients.isEmpty()) {
            throw new MessagingException("Email requires at least one recipient");
        }
        Address[] addresses = new Address[recipients.size()];
        for (int index = 0; index < recipients.size(); index++) {
            addresses[index] = new InternetAddress(recipients.get(index));
        }
        return addresses;
    }

    /**
     * 按上下文构建 JavaMail 会话属性。
     *
     * <p>隐式 SSL 与 STARTTLS 互斥设置，避免两者同时开启时依赖实现内部优先级。
     * 两种情况都强制校验服务端证书身份。</p>
     *
     * @param context 连接参数
     * @return 会话属性
     */
    private Properties buildProperties(EmailContext context) {
        Properties properties = new Properties();
        properties.setProperty(EmailConstant.MAIL_SMTP_AUTH, EmailConstant.DEFAULT_MAIL_SMTP_AUTH);
        properties.setProperty(EmailConstant.MAIL_SMTP_HOST, context.getHost());
        properties.setProperty(EmailConstant.MAIL_SMTP_PORT, Integer.toString(context.getPort()));
        if (context.isSsl()) {
            properties.setProperty(EmailConstant.MAIL_SMTP_SSL_ENABLE,
                    EmailConstant.DEFAULT_MAIL_SMTP_SSL_ENABLE);
            properties.setProperty(EmailConstant.MAIL_SMTP_SSL_CHECK_SERVER_IDENTITY,
                    EmailConstant.DEFAULT_MAIL_SMTP_SSL_CHECK_SERVER_IDENTITY);
        } else {
            properties.setProperty(EmailConstant.MAIL_SMTP_STARTTLS_ENABLE,
                    EmailConstant.DEFAULT_MAIL_SMTP_STARTTLS_ENABLE);
            properties.setProperty(EmailConstant.MAIL_SMTP_STARTTLS_REQUIRED,
                    EmailConstant.DEFAULT_MAIL_SMTP_STARTTLS_REQUIRED);
        }
        properties.setProperty(EmailConstant.MAIL_SMTP_CONNECTIONTIMEOUT,
                EmailConstant.DEFAULT_MAIL_SMTP_CONNECTIONTIMEOUT);
        properties.setProperty(EmailConstant.MAIL_SMTP_TIMEOUT,
                EmailConstant.DEFAULT_MAIL_SMTP_TIMEOUT);
        properties.setProperty(EmailConstant.MAIL_SMTP_WRITETIMEOUT,
                EmailConstant.DEFAULT_MAIL_SMTP_WRITETIMEOUT);
        properties.putAll(context.getExtra());
        return properties;
    }

    /**
     * 按投递阶段对异常分类，决定是否允许重试或切换提供商。
     *
     * @param exception 捕获的异常
     * @param connectionAttempted 是否已尝试建立连接
     * @param submissionAttempted 是否已开始提交邮件
     * @return 失败所处阶段
     */
    private MailFailureKind classify(Exception exception, boolean connectionAttempted,
                                     boolean submissionAttempted) {
        if (submissionAttempted) {
            return MailFailureKind.DELIVERY_UNKNOWN;
        }
        if (exception instanceof AuthenticationFailedException) {
            return MailFailureKind.PERMANENT_BEFORE_SEND;
        }
        if (connectionAttempted && exception instanceof MessagingException) {
            return MailFailureKind.RETRYABLE_BEFORE_SEND;
        }
        return MailFailureKind.PERMANENT_BEFORE_SEND;
    }
}
