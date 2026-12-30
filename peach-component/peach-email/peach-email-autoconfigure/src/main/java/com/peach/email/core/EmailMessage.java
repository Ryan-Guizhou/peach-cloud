package com.peach.email.core;

import com.peach.email.enums.MailPriority;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 业务邮件模型：统一描述发件人、收件人、主题与内容，以及附件、内嵌资源与自定义头。
 *
 * <p>收件人、抄送与密送分别保存，不自动合并：密送需要在 SMTP 投递时单独指定，
 * 否则会被写入可见头部而泄露。地址在构建时去重并丢弃空白条目。</p>
 *
 * <p>消息不可变，通过 {@link Builder} 创建。同一份内容要发给多个收件人时，
 * 使用 {@link #toBuilder()} 派生副本，避免重复构造正文与附件。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:44
 */
public class EmailMessage {

    private final String from;

    private final List<String> to;

    private final List<String> cc;

    private final List<String> bcc;

    private final String subject;

    private final String text;

    private final String html;

    private final List<Attachment> attachments;

    private final List<InlineResource> inlineResources;

    private final Map<String, String> headers;

    private final String replyTo;

    private final String idempotencyKey;

    /**
     * 重要性等级；{@code null} 表示不写入优先级头。
     */
    private final MailPriority priority;

    /**
     * 请求已读回执；{@code true} 时写入 {@code Disposition-Notification-To}。
     */
    private final boolean readReceiptRequested;

    private EmailMessage(Builder b) {
        this.from = b.from;
        this.to = Addresses.distinct(b.to);
        this.cc = Addresses.distinct(b.cc);
        this.bcc = Addresses.distinct(b.bcc);
        this.subject = b.subject;
        this.text = b.text;
        this.html = b.html;
        this.attachments = List.copyOf(b.attachments);
        this.inlineResources = List.copyOf(b.inlineResources);
        this.headers = b.headers == null ? Map.of() : Map.copyOf(b.headers);
        this.replyTo = b.replyTo;
        this.idempotencyKey = b.idempotencyKey;
        this.priority = b.priority;
        this.readReceiptRequested = b.readReceiptRequested;
    }

    public String getFrom() {
        return from;
    }

    public List<String> getTo() {
        return to;
    }

    public List<String> getCc() {
        return cc;
    }

    public List<String> getBcc() {
        return bcc;
    }

    public String getSubject() {
        return subject;
    }

    public String getText() {
        return text;
    }

    public String getHtml() {
        return html;
    }

    public List<Attachment> getAttachments() {
        return attachments;
    }

    public List<InlineResource> getInlineResources() {
        return inlineResources;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getReplyTo() {
        return replyTo;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public MailPriority getPriority() {
        return priority;
    }

    public boolean isReadReceiptRequested() {
        return readReceiptRequested;
    }

    /**
     * 判断是否存在任何有效收件人，包含抄送与密送。
     *
     * @return 至少有一个有效地址时返回 {@code true}
     */
    public boolean hasRecipients() {
        return !Addresses.isEmpty(to) || !Addresses.isEmpty(cc) || !Addresses.isEmpty(bcc);
    }

    /**
     * 汇总全部收件人，用于 SMTP 投递时的收件人参数。
     *
     * @return 去重后的收件人、抄送与密送地址
     */
    public List<String> allRecipients() {
        return Addresses.distinct(to, cc, bcc);
    }

    /**
     * 基于当前内容创建可修改副本，用于批量发送时替换收件人。
     *
     * @return 复制当前全部字段的构建器
     */
    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.from = this.from;
        builder.to = new ArrayList<String>(this.to);
        builder.cc = new ArrayList<String>(this.cc);
        builder.bcc = new ArrayList<String>(this.bcc);
        builder.subject = this.subject;
        builder.text = this.text;
        builder.html = this.html;
        builder.attachments = new ArrayList<Attachment>(this.attachments);
        builder.inlineResources = new ArrayList<InlineResource>(this.inlineResources);
        builder.headers = this.headers.isEmpty() ? null : new java.util.LinkedHashMap<String, String>(this.headers);
        builder.replyTo = this.replyTo;
        builder.idempotencyKey = this.idempotencyKey;
        builder.priority = this.priority;
        builder.readReceiptRequested = this.readReceiptRequested;
        return builder;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 邮件构建器。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    public static class Builder {

        private String from;

        private List<String> to = new ArrayList<String>();

        private List<String> cc = new ArrayList<String>();

        private List<String> bcc = new ArrayList<String>();

        private String subject;

        private String text;

        private String html;

        private List<Attachment> attachments = new ArrayList<Attachment>();

        private List<InlineResource> inlineResources = new ArrayList<InlineResource>();

        private Map<String, String> headers;

        private String replyTo;

        private String idempotencyKey;

        private MailPriority priority;

        private boolean readReceiptRequested;

        public Builder from(String v) {
            this.from = v;
            return this;
        }

        public Builder to(List<String> v) {
            this.to = v == null ? new ArrayList<String>() : v;
            return this;
        }

        public Builder to(String... v) {
            this.to = v == null ? new ArrayList<String>() : new ArrayList<String>(List.of(v));
            return this;
        }

        public Builder addTo(String v) {
            this.to.add(v);
            return this;
        }

        public Builder cc(List<String> v) {
            this.cc = v == null ? new ArrayList<String>() : v;
            return this;
        }

        public Builder cc(String... v) {
            this.cc = v == null ? new ArrayList<String>() : new ArrayList<String>(List.of(v));
            return this;
        }

        public Builder addCc(String v) {
            this.cc.add(v);
            return this;
        }

        public Builder bcc(List<String> v) {
            this.bcc = v == null ? new ArrayList<String>() : v;
            return this;
        }

        public Builder bcc(String... v) {
            this.bcc = v == null ? new ArrayList<String>() : new ArrayList<String>(List.of(v));
            return this;
        }

        public Builder addBcc(String v) {
            this.bcc.add(v);
            return this;
        }

        public Builder subject(String v) {
            this.subject = v;
            return this;
        }

        public Builder text(String v) {
            this.text = v;
            return this;
        }

        public Builder html(String v) {
            this.html = v;
            return this;
        }

        public Builder attachments(List<Attachment> v) {
            this.attachments = v == null ? new ArrayList<Attachment>() : v;
            return this;
        }

        public Builder addAttachment(Attachment v) {
            this.attachments.add(v);
            return this;
        }

        public Builder addAttachment(String filename, String contentType, String disposition) {
            this.attachments.add(new Attachment(filename, contentType, disposition));
            return this;
        }

        public Builder inlineResources(List<InlineResource> v) {
            this.inlineResources = v == null ? new ArrayList<InlineResource>() : v;
            return this;
        }

        public Builder addInlineResource(InlineResource v) {
            this.inlineResources.add(v);
            return this;
        }

        public Builder headers(Map<String, String> v) {
            this.headers = v;
            return this;
        }

        public Builder replyTo(String v) {
            this.replyTo = v;
            return this;
        }

        public Builder idempotencyKey(String v) {
            this.idempotencyKey = v;
            return this;
        }

        public Builder priority(MailPriority v) {
            this.priority = v;
            return this;
        }

        public Builder requestReadReceipt(boolean v) {
            this.readReceiptRequested = v;
            return this;
        }

        /**
         * 生成不可变的邮件对象。
         *
         * @return 邮件对象
         */
        public EmailMessage build() {
            return new EmailMessage(this);
        }
    }
}
