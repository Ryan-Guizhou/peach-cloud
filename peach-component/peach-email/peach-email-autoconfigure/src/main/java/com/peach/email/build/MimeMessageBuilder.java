package com.peach.email.build;

import com.peach.email.core.Attachment;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.InlineResource;

import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.activation.FileDataSource;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.MessagingException;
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
 * 结构采用 multipart/mixed + multipart/alternative (+ multipart/related) 组合
 * 以兼容多客户端并支持附件与内嵌资源。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:05
 */
public class MimeMessageBuilder {

    private MimeMessageBuilder() {
        throw new IllegalStateException("Utility class");
    }

    /** HTML 邮件正文的媒体类型和字符集。 */
    private static final String HTML_UTF8_CONTENT_TYPE = "text/html; charset=UTF-8";

    /** 构造邮件时指定的字符集。 */
    private static final String UTF8_CHARSET = "UTF-8";


    /** 构建 MimeMessage */
    public static MimeMessage build(Session session, EmailMessage message) throws MessagingException {
        MimeMessage mime = new MimeMessage(session);
        applyHeaders(mime, message);
        applyBody(mime, message);
        mime.saveChanges();
        return mime;
    }

    /**
     * 将邮件扩展头写入 MIME 消息。
     *
     * @param mime MIME消息
     * @param message 消息内容
     */
    private static void applyHeaders(MimeMessage mime, EmailMessage message) throws MessagingException {
        mime.setFrom(new InternetAddress(message.getFrom()));

        for (String s : message.getTo()) {
            mime.addRecipients(Message.RecipientType.TO, InternetAddress.parse(s));
        }
        for (String t : message.getCc()) {
            mime.addRecipients(Message.RecipientType.CC, InternetAddress.parse(t));
        }
        for (String t : message.getBcc()) {
            mime.addRecipients(Message.RecipientType.BCC, InternetAddress.parse(t));
        }
        if (message.getReplyTo() != null) {
            mime.setReplyTo(new InternetAddress[]{new InternetAddress(message.getReplyTo())});
        }
        mime.setSubject(message.getSubject(), UTF8_CHARSET);
        if (message.getHeaders() != null) {
            for (Map.Entry<String,String> e : message.getHeaders().entrySet()) {
                mime.addHeader(e.getKey(), e.getValue());
            }
        }
    }

    /**
     * 按正文与附件类型选择 MIME 结构。
     *
     * @param mime MIME消息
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
                                                         boolean hasHtml, boolean hasText) throws MessagingException {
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
     * @param mime MIME消息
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

    /** 添加附件到 mixed 部分 */
    private static void addAttachments(MimeMultipart mixed, List<Attachment> attachments) throws MessagingException {
        if (attachments == null) {
            return;
        }
        for (Attachment a : attachments) {
            if (a == null) {
                throw new MessagingException("Attachment must not be null");
            }
            MimeBodyPart part = new MimeBodyPart();
            DataSource ds;
            byte[] content = a.content();
            if (content != null) {
                ds = new ByteArrayDataSource(content, a.contentType() != null ? a.contentType() : "application/octet-stream");
            } else {
                ds = new FileDataSource(requireReadableFile(a.path(), "Attachment"));
            }
            part.setDataHandler(new DataHandler(ds));
            if (a.filename() != null) {
                part.setFileName(a.filename());
            }
            if (a.disposition() != null) {
                part.setDisposition(a.disposition());
            }
            mixed.addBodyPart(part);
        }
    }

    /** 添加内嵌资源到 related 部分（通过 CID 引用） */
    private static void addInlineResources(MimeMultipart related, List<InlineResource> inlineResources) throws MessagingException {
        if (inlineResources == null) {
            return;
        }
        for (InlineResource r : inlineResources) {
            if (r == null) {
                throw new MessagingException("Inline resource must not be null");
            }
            MimeBodyPart part = new MimeBodyPart();
            DataSource ds;
            byte[] content = r.content();
            if (content != null) {
                ds = new ByteArrayDataSource(content, r.contentType() != null ? r.contentType() : "application/octet-stream");
            } else {
                ds = new FileDataSource(requireReadableFile(r.path(), "Inline resource"));
            }
            part.setDataHandler(new DataHandler(ds));
            if (r.contentId() != null) {
                part.setHeader("Content-ID", "<" + r.contentId() + ">");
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
