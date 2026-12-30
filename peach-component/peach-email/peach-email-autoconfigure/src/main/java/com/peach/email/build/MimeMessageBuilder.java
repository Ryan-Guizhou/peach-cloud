package com.peach.email.build;

import com.peach.email.core.Attachment;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.InlineResource;
import com.peach.email.enums.MailPriority;

import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.activation.FileDataSource;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 将领域模型 EmailMessage 构建为可发送的 MimeMessage。
 *
 * <p>结构采用 multipart/mixed + multipart/alternative (+ multipart/related) 组合，
 * 以兼容多客户端并支持附件与内嵌资源。</p>
 *
 * <p>密送地址不写入任何可见头部，只在 SMTP 投递时作为信封收件人传入；
 * 否则收件人可在原始邮件中看到密送名单。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:05
 */
public class MimeMessageBuilder {

    private MimeMessageBuilder() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * HTML 邮件正文的媒体类型和字符集。
     */
    private static final String HTML_UTF8_CONTENT_TYPE = "text/html; charset=UTF-8";

    /**
     * 构造邮件时指定的字符集。
     */
    private static final String UTF8_CHARSET = "UTF-8";

    /**
     * 构建 MimeMessage。
     *
     * @param session 邮件会话对象，用于创建 {@link MimeMessage}，不能为 {@code null}
     * @param message 邮件消息对象，包含待填充的邮件头与正文内容，不能为 {@code null}
     * @return 构建完成的 {@link MimeMessage} 实例，可直接用于发送或存储
     * @throws MessagingException 在创建、设置邮件头或正文、保存变更过程中发生错误时抛出
     */
    public static MimeMessage build(Session session, EmailMessage message) throws MessagingException {
        MimeMessage mime = new MimeMessage(session);
        applyHeaders(mime, message);
        applyBody(mime, message);
        mime.saveChanges();
        return mime;
    }

    /**
     * 写入邮件头部。
     *
     * <p>密送不在本方法处理：{@code BCC} 头部会让所有收件人看到密送名单，
     * 密送地址仅通过 {@link EmailMessage#allRecipients()} 交给 SMTP 信封。</p>
     *
     * @param mime MIME 消息
     * @param message 消息内容
     */
    private static void applyHeaders(MimeMessage mime, EmailMessage message) throws MessagingException {
        mime.setFrom(new InternetAddress(message.getFrom()));
        setAddresses(mime, Message.RecipientType.TO, message.getTo());
        setAddresses(mime, Message.RecipientType.CC, message.getCc());
        if (message.getReplyTo() != null) {
            mime.setReplyTo(new InternetAddress[]{new InternetAddress(message.getReplyTo())});
        }
        mime.setSubject(message.getSubject(), UTF8_CHARSET);
        applyPriority(mime, message.getPriority());
        applyReadReceipt(mime, message);
        if (message.getHeaders() != null) {
            for (Map.Entry<String, String> entry : message.getHeaders().entrySet()) {
                mime.addHeader(entry.getKey(), entry.getValue());
            }
        }
    }

    /**
     * 批量写入一类收件人地址。
     *
     * @param mime MIME 消息
     * @param type 收件人类型
     * @param addresses 地址列表
     */
    private static void setAddresses(MimeMessage mime, Message.RecipientType type,
                                     List<String> addresses) throws MessagingException {
        if (addresses == null || addresses.isEmpty()) {
            return;
        }
        for (String address : addresses) {
            mime.addRecipients(type, InternetAddress.parse(address, true));
        }
    }

    /**
     * 写入三种等价的优先级头，兼容不同客户端实现。
     *
     * @param mime MIME 消息
     * @param priority 优先级；{@code null} 时不写入
     */
    private static void applyPriority(MimeMessage mime, MailPriority priority) throws MessagingException {
        if (priority == null) {
            return;
        }
        mime.setHeader("X-Priority", priority.getXPriority());
        mime.setHeader("Importance", priority.getImportance());
        mime.setHeader("Priority", priority.getPriority());
    }

    /**
     * 写入已读回执请求，回执地址默认为发件人。
     *
     * @param mime MIME 消息
     * @param message 消息内容
     */
    private static void applyReadReceipt(MimeMessage mime, EmailMessage message) throws MessagingException {
        if (!message.isReadReceiptRequested() || message.getFrom() == null) {
            return;
        }
        mime.setHeader("Disposition-Notification-To", message.getFrom());
        mime.setHeader("Return-Receipt-To", message.getFrom());
    }

    /**
     * 按正文与附件类型选择 MIME 结构。
     *
     * @param mime MIME 消息
     * @param message 消息内容
     */
    private static void applyBody(MimeMessage mime, EmailMessage message) throws MessagingException {
        boolean hasAttachments = message.getAttachments() != null && !message.getAttachments().isEmpty();
        boolean hasInline = message.getInlineResources() != null && !message.getInlineResources().isEmpty();
        boolean hasHtml = message.getHtml() != null;
        boolean hasText = message.getText() != null;

        if (hasAttachments || hasInline) {
            mime.setContent(buildMixedContent(message, hasAttachments, hasInline, hasHtml, hasText));
            return;
        }
        applySimpleBody(mime, message, hasHtml, hasText);
    }

    /**
     * 构建含附件的混合正文。
     *
     * @param message 消息内容
     * @param hasAttachments 是否带附件
     * @param hasInline 是否含内嵌资源
     * @param hasHtml 是否含富文本
     * @param hasText 是否含纯文本
     * @return 混合邮件内容
     */
    private static MimeMultipart buildMixedContent(EmailMessage message, boolean hasAttachments,
                                                   boolean hasInline, boolean hasHtml, boolean hasText)
            throws MessagingException {
        MimeMultipart mixed = new MimeMultipart("mixed");
        MimeBodyPart alternativePartHolder = new MimeBodyPart();
        alternativePartHolder.setContent(buildAlternativeContent(message, hasInline, hasHtml, hasText));
        mixed.addBodyPart(alternativePartHolder);
        if (hasAttachments) {
            addAttachments(mixed, message.getAttachments());
        }
        return mixed;
    }

    /**
     * 组合纯文本和 HTML 两种候选正文。
     *
     * @param message 消息内容
     * @param hasInline 是否含内嵌资源
     * @param hasHtml 是否含富文本
     * @param hasText 是否含纯文本
     * @return 可替代的正文格式
     */
    private static MimeMultipart buildAlternativeContent(EmailMessage message, boolean hasInline,
                                                         boolean hasHtml, boolean hasText)
            throws MessagingException {
        MimeMultipart alternative = new MimeMultipart("alternative");
        if (hasText) {
            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setText(message.getText(), UTF8_CHARSET);
            alternative.addBodyPart(textPart);
        }
        if (hasHtml) {
            if (hasInline) {
                MimeMultipart related = new MimeMultipart("related");
                MimeBodyPart htmlPart = new MimeBodyPart();
                htmlPart.setContent(message.getHtml(), HTML_UTF8_CONTENT_TYPE);
                related.addBodyPart(htmlPart);
                addInlineResources(related, message.getInlineResources());
                MimeBodyPart relatedHolder = new MimeBodyPart();
                relatedHolder.setContent(related);
                alternative.addBodyPart(relatedHolder);
            } else {
                MimeBodyPart htmlPartBody = new MimeBodyPart();
                htmlPartBody.setContent(message.getHtml(), HTML_UTF8_CONTENT_TYPE);
                alternative.addBodyPart(htmlPartBody);
            }
        }
        return alternative;
    }

    /**
     * 写入无需多部件封装的邮件正文。
     *
     * @param mime MIME 消息
     * @param message 消息内容
     * @param hasHtml 是否含富文本
     * @param hasText 是否含纯文本
     */
    private static void applySimpleBody(MimeMessage mime, EmailMessage message, boolean hasHtml, boolean hasText)
            throws MessagingException {
        if (hasHtml && hasText) {
            MimeMultipart alternative = new MimeMultipart("alternative");
            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setText(message.getText(), UTF8_CHARSET);
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(message.getHtml(), HTML_UTF8_CONTENT_TYPE);
            alternative.addBodyPart(textPart);
            alternative.addBodyPart(htmlPart);
            mime.setContent(alternative);
        } else if (hasHtml) {
            mime.setContent(message.getHtml(), HTML_UTF8_CONTENT_TYPE);
        } else if (hasText) {
            mime.setText(message.getText(), UTF8_CHARSET);
        }
    }

    /**
     * 添加附件到 mixed 部分。
     *
     * @param mixed 混合正文
     * @param attachments 附件集合
     */
    private static void addAttachments(MimeMultipart mixed, List<Attachment> attachments)
            throws MessagingException {
        if (attachments == null) {
            return;
        }
        for (Attachment attachment : attachments) {
            if (attachment == null) {
                throw new MessagingException("Attachment must not be null");
            }
            MimeBodyPart part = new MimeBodyPart();
            byte[] content = attachment.content();
            DataSource dataSource;
            if (content != null) {
                dataSource = new ByteArrayDataSource(content, attachment.contentType() != null
                        ? attachment.contentType() : "application/octet-stream");
            } else {
                dataSource = new FileDataSource(requireReadableFile(attachment.path(), "Attachment"));
            }
            part.setDataHandler(new DataHandler(dataSource));
            if (attachment.filename() != null) {
                part.setFileName(attachment.filename());
            }
            if (attachment.disposition() != null) {
                part.setDisposition(attachment.disposition());
            }
            mixed.addBodyPart(part);
        }
    }

    /**
     * 添加内嵌资源到 related 部分，通过 CID 引用。
     *
     * @param related 关联正文
     * @param inlineResources 内嵌资源集合
     */
    private static void addInlineResources(MimeMultipart related, List<InlineResource> inlineResources)
            throws MessagingException {
        if (inlineResources == null) {
            return;
        }
        for (InlineResource resource : inlineResources) {
            if (resource == null) {
                throw new MessagingException("Inline resource must not be null");
            }
            MimeBodyPart part = new MimeBodyPart();
            byte[] content = resource.content();
            DataSource dataSource;
            if (content != null) {
                dataSource = new ByteArrayDataSource(content, resource.contentType() != null
                        ? resource.contentType() : "application/octet-stream");
            } else {
                dataSource = new FileDataSource(requireReadableFile(resource.path(), "Inline resource"));
            }
            part.setDataHandler(new DataHandler(dataSource));
            if (resource.contentId() != null) {
                part.setHeader("Content-ID", "<" + resource.contentId() + ">");
            }
            related.addBodyPart(part);
        }
    }

    /**
     * 发送之前校验文件资源。构建阶段拒绝不存在的文件，避免附件静默丢失。
     *
     * @param filePath 资源路径
     * @param kind 资源类型
     * @return 已验证的路径
     * @throws MessagingException 路径无效、不是可读文件时抛出
     */
    private static String requireReadableFile(String filePath, String kind) throws MessagingException {
        if (filePath == null || filePath.isBlank()) {
            throw new MessagingException(kind + " requires content or a readable file path");
        }
        try {
            Path path = Path.of(filePath);
            if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
                throw new MessagingException(kind + " file is not readable");
            }
        } catch (InvalidPathException ex) {
            throw new MessagingException(kind + " file path is invalid", ex);
        }
        return filePath;
    }
}
