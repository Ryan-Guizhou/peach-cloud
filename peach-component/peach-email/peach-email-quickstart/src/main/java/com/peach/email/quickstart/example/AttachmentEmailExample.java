package com.peach.email.quickstart.example;

import com.peach.email.core.Attachment;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.SendResult;
import com.peach.email.service.MailClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * 附件邮件示例：内存字节附件、二进制附件与本地文件路径附件。
 *
 * <p>三种来源适用场景不同：</p>
 * <ul>
 *     <li><b>内存字节</b>：内容由程序生成或已读入内存，适合小文件。</li>
 *     <li><b>二进制字节</b>：图片、PDF 等，必须显式给出 contentType，否则客户端可能无法预览。</li>
 *     <li><b>文件路径</b>：大文件不必整体读入内存，由 JavaMail 流式读取；
 *         路径必须在发送时仍可读，且构建阶段就会校验，文件不存在直接失败。</li>
 * </ul>
 *
 * <p>附件的 {@code disposition} 决定客户端如何呈现：{@code attachment} 显示为附件图标，
 * {@code inline} 会尝试在正文中显示。图片要内嵌到正文请用 {@code InlineResource} 加 CID，
 * 而不是把附件设为 inline。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:10
 */
@Slf4j
@Service
public class AttachmentEmailExample {

    /**
     * 示例文本附件的二进制内容。
     */
    private static final byte[] GUIDE_BYTES = "peach-email quickstart guide".getBytes(StandardCharsets.UTF_8);

    /**
     * 1x1 透明 PNG，用于演示二进制附件。
     */
    private static final byte[] SAMPLE_PNG = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    private final MailClient mailClient;
    private final String provider;
    private final String from;
    private final String to;

    /**
     * 注入附件示例使用的投递服务。
     *
     * @param mailClient 邮件发送服务
     * @param from 来源地址
     * @param to 目标地址
     * @param provider 服务提供者
     */
    public AttachmentEmailExample(MailClient mailClient,
                                  @Value("${quickstart.email.demo.from}") String from,
                                  @Value("${quickstart.email.demo.to}") String to,
                                  @Value("${quickstart.email.demo.provider}") String provider) {
        this.mailClient = mailClient;
        this.provider = provider;
        this.from = from;
        this.to = to;
    }

    /**
     * 发送带单个文本附件的邮件。
     *
     * @return 发送结果
     */
    public SendResult sendTextAttachment() {
        Attachment attachment = new Attachment(
                "guide.txt",
                "text/plain",
                GUIDE_BYTES,
                null,
                Attachment.AttachmentType.ATTACHMENT.getType());
        SendResult result = mailClient.send(provider, baseMessage("Quickstart guide")
                .text("See the attached guide.")
                .addAttachment(attachment)
                .build());
        log.info("text attachment send, success={}, provider={}",
                result.isSuccess(), result.getProvider());
        return result;
    }

    /**
     * 发送同时包含文本与二进制附件的邮件，演示多附件。
     *
     * @return 发送结果
     */
    public SendResult sendMultipleAttachments() {
        Attachment text = new Attachment("readme.txt", "text/plain", GUIDE_BYTES, null,
                Attachment.AttachmentType.ATTACHMENT.getType());
        Attachment image = new Attachment("sample.png", "image/png", SAMPLE_PNG, null,
                Attachment.AttachmentType.ATTACHMENT.getType());
        SendResult result = mailClient.send(provider, baseMessage("Quickstart attachments")
                .text("Two attachments are included: a text file and a PNG image.")
                .addAttachment(text)
                .addAttachment(image)
                .build());
        log.info("multiple attachment send, success={}, provider={}, count={}",
                result.isSuccess(), result.getProvider(), 2);
        return result;
    }

    /**
     * 从本地文件路径发送附件，避免大文件整体读入内存。
     *
     * <p>文件在构建 MIME 阶段就会校验可读性，不存在时直接失败而不是静默丢失附件。</p>
     *
     * @param filePath 本地可读文件路径
     * @return 发送结果
     */
    public SendResult sendFromFile(String filePath) {
        Path path = Path.of(filePath);
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new IllegalArgumentException("Attachment file is not readable: " + filePath);
        }
        Attachment attachment = new Attachment(
                path.getFileName().toString(),
                probeContentType(path),
                null,
                filePath,
                Attachment.AttachmentType.ATTACHMENT.getType());
        SendResult result = mailClient.send(provider, baseMessage("Quickstart file attachment")
                .text("The attachment is streamed from a local file.")
                .addAttachment(attachment)
                .build());
        log.info("file attachment send, success={}, provider={}",
                result.isSuccess(), result.getProvider());
        return result;
    }

    /**
     * 探测文件 MIME 类型，无法识别时退回通用二进制类型。
     *
     * @param path 文件路径
     * @return MIME 类型
     */
    private static String probeContentType(Path path) {
        try {
            String probed = Files.probeContentType(path);
            return probed == null ? "application/octet-stream" : probed;
        } catch (Exception exception) {
            return "application/octet-stream";
        }
    }

    /**
     * 构造附件示例的基础邮件。
     *
     * @param subject 邮件主题
     * @return 邮件构建器
     */
    private EmailMessage.Builder baseMessage(String subject) {
        return EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .subject(subject)
                .idempotencyKey("qs:email:attach:" + UUID.randomUUID());
    }
}
