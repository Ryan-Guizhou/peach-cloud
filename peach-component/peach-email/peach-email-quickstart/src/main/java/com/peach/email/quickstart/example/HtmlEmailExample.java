package com.peach.email.quickstart.example;

import com.peach.email.core.Addresses;
import com.peach.email.core.Attachment;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.InlineResource;
import com.peach.email.core.SendResult;
import com.peach.email.service.MailClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * HTML 邮件示例：品牌头部、数据表格、行动按钮与页脚。
 *
 * <p>邮件 HTML 与网页 HTML 的约束不同：多数客户端不支持 {@code <style>} 块、Flexbox 与 Grid，
 * 因此布局使用表格加内联样式，宽度固定为 600px 以适配主流阅读区。</p>
 *
 * <p>正文同时提供纯文本版本，由 {@code multipart/alternative} 承载，客户端自动选择。
 * 内嵌图片通过 {@code multipart/related} 与 CID 引用，HTML 里的 {@code cid:} 必须与
 * {@link InlineResource} 的 contentId 一致。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:10
 */
@Slf4j
@Service
public class HtmlEmailExample {

    /**
     * 128x128 品牌徽标 PNG，渐变圆角底加白色字母，内嵌到邮件头部。
     */
    private static final byte[] LOGO_PNG = Base64.getDecoder().decode(
            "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");


    private final MailClient mailClient;
    private final String provider;
    private final String from;
    private final String to;
    private final List<String> cc;

    /**
     * 附件资源所在目录，随 jar 打包，不依赖运行时外部文件。
     */
    private static final String ATTACH_DIR = "attach/";

    /**
     * 为 HTML 邮件示例配置发送入口。
     *
     * @param mailClient 邮件发送服务
     * @param from 来源地址
     * @param to 目标地址
     * @param cc 抄送地址，逗号分隔
     * @param provider 服务提供者
     */
    public HtmlEmailExample(MailClient mailClient,
                            @Value("${quickstart.email.demo.from}") String from,
                            @Value("${quickstart.email.demo.to}") String to,
                            @Value("${quickstart.email.demo.cc:}") String cc,
                            @Value("${quickstart.email.demo.provider}") String provider) {
        this.mailClient = mailClient;
        this.provider = provider;
        this.from = from;
        this.to = to;
        this.cc = Addresses.split(cc);
    }

    /**
     * 发送带品牌头部、数据表格、附件与行动按钮的 HTML 邮件。
     *
     * <p>附件从 classpath 读取，随 jar 一起分发，因此本地运行与打包运行行为一致。</p>
     *
     * @param displayName 展示名，仅用于固定演示文案
     * @return 发送结果
     */
    public SendResult sendRichHtml(String displayName) {
        String name = displayName == null || displayName.isBlank() ? "Peach" : displayName;
        InlineResource logo = new InlineResource("peach-logo", "image/png", LOGO_PNG, null);

        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .cc(cc)
                .subject("Peach 订单通知")
                .text(buildText(name))
                .html(buildHtml(name))
                .inlineResources(List.of(logo))
                .addAttachment(classpathAttachment("attach1.jpg", "image/jpeg"))
                .addAttachment(classpathAttachment("attach2.pdf", "application/pdf"))
                .idempotencyKey("qs:email:html:" + UUID.randomUUID())
                .build();

        SendResult result = mailClient.send(provider, message);
        log.info("html send, success={}, provider={}, ccCount={}, inlineCount={}, attachmentCount={}",
                result.isSuccess(), result.getProvider(), cc.size(),
                message.getInlineResources().size(), message.getAttachments().size());
        return result;
    }

    /**
     * 从 classpath 读取附件并构造为字节附件。
     *
     * @param filename 附件文件名，同时也是 classpath 下的资源名
     * @param contentType 附件 MIME 类型
     * @return 带字节内容的附件
     * @throws IllegalStateException 资源缺失或读取失败时抛出
     */
    private Attachment classpathAttachment(String filename, String contentType) {
        String location = ATTACH_DIR + filename;
        try (java.io.InputStream in = getClass().getClassLoader().getResourceAsStream(location)) {
            if (in == null) {
                throw new IllegalStateException("Attachment resource not found: " + location);
            }
            byte[] bytes = in.readAllBytes();
            return new Attachment(filename, contentType, bytes, null,
                    Attachment.AttachmentType.ATTACHMENT.getType());
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Failed to read attachment resource: " + location, exception);
        }
    }

    /**
     * 发送纯文本邮件，用于对比 HTML 与纯文本的差异。
     *
     * @return 发送结果
     */
    public SendResult sendPlainText() {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .cc(cc)
                .subject("Peach plain notice")
                .text("This is a plain-text only message.\n"
                        + "Some clients prefer this form, and it always renders as-is.")
                .idempotencyKey("qs:email:plain:" + UUID.randomUUID())
                .build();
        SendResult result = mailClient.send(provider, message);
        log.info("plain send, success={}, provider={}, ccCount={}",
                result.isSuccess(), result.getProvider(), cc.size());
        return result;
    }

    /**
     * 构造纯文本降级正文。
     *
     * @param name 收件人展示名
     * @return 纯文本正文
     */
    private String buildText(String name) {
        return """
                Hello %s,

                Your Peach order summary is ready.

                  Pro plan      x1    CNY  99.00
                  Extra seat    x2    CNY  20.00
                  ----------------------------------
                  Total               CNY 119.00

                View details: https://example.com/orders

                This is an automated message, please do not reply.
                """.formatted(name);
    }

    /**
     * 构造带品牌头部、数据表格与行动按钮的 HTML 正文。
     *
     * <p>布局全部使用表格与内联样式，兼容不支持 {@code <style>} 的客户端。</p>
     *
     * @param name 收件人展示名
     * @return HTML 正文
     */
    private String buildHtml(String name) {
        String safeName = escapeHtml(name);
        return TEMPLATE.replace("{{name}}", safeName);
    }

    /**
     * HTML 模板骨架，布局全部使用表格与内联样式，兼容不支持 style 块的客户端。
     */
    private static final String TEMPLATE = """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Peach 订单通知</title>
            </head>
            <body style="margin:0;padding:0;background-color:#f4f5f7;">
              <!-- 预头部：收件箱列表摘要，不占用正文空间 -->
              <div style="display:none;max-height:0;overflow:hidden;opacity:0;">
                Your Peach order summary is ready. Total CNY 119.00.
              </div>

              <table role="presentation" width="100%" cellpadding="0" cellspacing="0"
                     border="0" style="background-color:#f4f5f7;">
                <tr>
                  <td align="center" style="padding:32px 16px;">

                    <table role="presentation" width="600" cellpadding="0" cellspacing="0"
                           border="0" style="width:100%;max-width:600px;background-color:#ffffff;
                           border-radius:12px;overflow:hidden;
                           box-shadow:0 1px 3px rgba(16,24,40,0.08);">

                      <!-- 品牌头部：渐变底加徽标 -->
                      <tr>
                        <td style="padding:28px 32px;background-color:#ff7a45;
                                   background-image:linear-gradient(135deg,#ff9a3c,#ff6b8a);">
                          <table role="presentation" cellpadding="0" cellspacing="0" border="0">
                            <tr>
                              <td style="vertical-align:middle;">
                                <img src="cid:peach-logo" alt="Peach" width="44" height="44"
                                     style="display:block;border:0;border-radius:10px;">
                              </td>
                              <td style="vertical-align:middle;padding-left:12px;">
                                <div style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',
                                            Roboto,Helvetica,Arial,sans-serif;font-size:20px;
                                            font-weight:700;color:#ffffff;line-height:1.2;">
                                  Peach
                                </div>
                                <div style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',
                                            Roboto,Helvetica,Arial,sans-serif;font-size:13px;
                                            color:#ffe6d9;line-height:1.4;margin-top:2px;">
                                  订单通知
                                </div>
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>

                      <!-- 正文 -->
                      <tr>
                        <td style="padding:32px;">
                          <p style="margin:0 0 8px;font-family:-apple-system,BlinkMacSystemFont,
                                    'Segoe UI',Roboto,Helvetica,Arial,sans-serif;
                                    font-size:16px;line-height:1.6;color:#1f2937;">
                            Hello <strong>{{name}}</strong>,
                          </p>
                          <p style="margin:0 0 24px;font-family:-apple-system,BlinkMacSystemFont,
                                    'Segoe UI',Roboto,Helvetica,Arial,sans-serif;
                                    font-size:14px;line-height:1.7;color:#4b5563;">
                            Your order has been confirmed. The summary is listed below,
                            and two files are attached:
                            <strong>attach1.jpg</strong> and <strong>attach2.pdf</strong>.
                          </p>

                          <!-- 数据表格 -->
                          <table role="presentation" width="100%" cellpadding="0" cellspacing="0"
                                 border="0" style="border-collapse:collapse;font-family:
                                 -apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,
                                 Arial,sans-serif;font-size:14px;">
                            <thead>
                              <tr style="background-color:#f9fafb;">
                                <th align="left" style="padding:10px 12px;color:#6b7280;
                                    font-weight:600;font-size:12px;text-transform:uppercase;
                                    letter-spacing:0.04em;border-bottom:1px solid #e5e7eb;">
                                  Item
                                </th>
                                <th align="center" style="padding:10px 12px;color:#6b7280;
                                    font-weight:600;font-size:12px;text-transform:uppercase;
                                    letter-spacing:0.04em;border-bottom:1px solid #e5e7eb;">
                                  Qty
                                </th>
                                <th align="right" style="padding:10px 12px;color:#6b7280;
                                    font-weight:600;font-size:12px;text-transform:uppercase;
                                    letter-spacing:0.04em;border-bottom:1px solid #e5e7eb;">
                                  Amount
                                </th>
                              </tr>
                            </thead>
                            <tbody>
                              <tr>
                                <td style="padding:12px;color:#1f2937;
                                    border-bottom:1px solid #f3f4f6;">Pro plan</td>
                                <td align="center" style="padding:12px;color:#4b5563;
                                    border-bottom:1px solid #f3f4f6;">1</td>
                                <td align="right" style="padding:12px;color:#1f2937;
                                    border-bottom:1px solid #f3f4f6;">CNY 99.00</td>
                              </tr>
                              <tr>
                                <td style="padding:12px;color:#1f2937;
                                    border-bottom:1px solid #f3f4f6;">Extra seat</td>
                                <td align="center" style="padding:12px;color:#4b5563;
                                    border-bottom:1px solid #f3f4f6;">2</td>
                                <td align="right" style="padding:12px;color:#1f2937;
                                    border-bottom:1px solid #f3f4f6;">CNY 20.00</td>
                              </tr>
                              <tr>
                                <td colspan="2" style="padding:14px 12px;font-weight:700;
                                    color:#1f2937;">Total</td>
                                <td align="right" style="padding:14px 12px;font-weight:700;
                                    color:#ff6b8a;font-size:16px;">CNY 119.00</td>
                              </tr>
                            </tbody>
                          </table>

                          <!-- 行动按钮：用表格实现，兼容 Outlook -->
                          <table role="presentation" cellpadding="0" cellspacing="0" border="0"
                                 style="margin:28px 0 0;">
                            <tr>
                              <td align="center" style="border-radius:8px;background-color:#ff7a45;
                                  background-image:linear-gradient(135deg,#ff9a3c,#ff6b8a);">
                                <a href="https://example.com/orders"
                                   style="display:inline-block;padding:13px 28px;
                                   font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',
                                   Roboto,Helvetica,Arial,sans-serif;font-size:14px;
                                   font-weight:600;color:#ffffff;text-decoration:none;
                                   border-radius:8px;">View details</a>
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>

                      <!-- 页脚 -->
                      <tr>
                        <td style="padding:20px 32px 28px;background-color:#f9fafb;
                                   border-top:1px solid #e5e7eb;">
                          <p style="margin:0;font-family:-apple-system,BlinkMacSystemFont,
                                    'Segoe UI',Roboto,Helvetica,Arial,sans-serif;
                                    font-size:12px;line-height:1.6;color:#9ca3af;">
                            This is an automated message, please do not reply.
                          </p>
                          <p style="margin:8px 0 0;font-family:-apple-system,BlinkMacSystemFont,
                                    'Segoe UI',Roboto,Helvetica,Arial,sans-serif;
                                    font-size:12px;line-height:1.6;color:#9ca3af;">
                            &copy; 2026 Peach. All rights reserved.
                          </p>
                        </td>
                      </tr>

                    </table>

                  </td>
                </tr>
              </table>
            </body>
            </html>
            """;

    /**
     * 转义 HTML 特殊字符，避免变量注入破坏结构。
     *
     * @param value 原始文本
     * @return 转义后的文本
     */
    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
