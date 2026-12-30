package com.peach.email.build;

import com.peach.email.core.EmailMessage;
import com.peach.email.enums.MailPriority;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证密送隐藏、批量抄送、优先级与回执头的构建契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
class MimeMessageBuilderHeaderTest {

    private final Session session = Session.getInstance(new Properties());

    /**
     * 密送地址不得出现在任何可见头部，只能通过信封收件人投递。
     */
    @Test
    void bccMustNotAppearInVisibleHeaders() throws Exception {
        EmailMessage message = baseMessage()
                .to(List.of("to@example.com"))
                .cc(List.of("cc1@example.com", "cc2@example.com"))
                .bcc(List.of("secret@example.com"))
                .build();

        MimeMessage mime = MimeMessageBuilder.build(session, message);

        assertThat(mime.getHeader("Bcc")).isNull();
        assertThat(mime.getAllRecipients())
                .extracting(Object::toString)
                .containsExactlyInAnyOrder("to@example.com", "cc1@example.com", "cc2@example.com");
        assertThat(message.allRecipients()).contains("secret@example.com");
    }

    /**
     * 多个抄送地址应全部写入 CC 头部。
     */
    @Test
    void multipleCcMustBePreserved() throws Exception {
        EmailMessage message = baseMessage()
                .to(List.of("to@example.com"))
                .cc(List.of("a@example.com", "b@example.com", "c@example.com"))
                .build();

        MimeMessage mime = MimeMessageBuilder.build(session, message);

        assertThat(mime.getHeader("Cc")).hasSize(1);
        assertThat(String.join(",", mime.getHeader("Cc")))
                .contains("a@example.com", "b@example.com", "c@example.com");
    }

    /**
     * 重复地址应去重，避免同一收件人收到多封。
     */
    @Test
    void duplicateAddressesShouldBeDeduplicated() {
        EmailMessage message = baseMessage()
                .to(List.of("same@example.com", "SAME@example.com", "other@example.com"))
                .cc(List.of("same@example.com"))
                .build();

        assertThat(message.getTo()).containsExactly("same@example.com", "other@example.com");
        assertThat(message.allRecipients()).containsExactly("same@example.com", "other@example.com");
    }

    /**
     * 高优先级应写入三种等价头部。
     */
    @Test
    void highPriorityShouldWriteAllHeaders() throws Exception {
        MimeMessage mime = MimeMessageBuilder.build(session,
                baseMessage().to(List.of("to@example.com"))
                        .priority(MailPriority.HIGH).build());

        assertThat(mime.getHeader("X-Priority", "1")).isEqualTo("1");
        assertThat(mime.getHeader("Importance", "High")).isEqualTo("High");
        assertThat(mime.getHeader("Priority", "urgent")).isEqualTo("urgent");
    }

    /**
     * 未设置优先级时不应写入优先级头。
     */
    @Test
    void absentPriorityShouldNotWriteHeaders() throws Exception {
        MimeMessage mime = MimeMessageBuilder.build(session,
                baseMessage().to(List.of("to@example.com")).build());

        assertThat(mime.getHeader("X-Priority")).isNull();
        assertThat(mime.getHeader("Importance")).isNull();
    }

    /**
     * 请求回执时应写入回执头，且地址为发件人。
     */
    @Test
    void readReceiptShouldPointToSender() throws Exception {
        MimeMessage mime = MimeMessageBuilder.build(session,
                baseMessage().to(List.of("to@example.com"))
                        .requestReadReceipt(true).build());

        assertThat(mime.getHeader("Disposition-Notification-To", "sender@example.com"))
                .isEqualTo("sender@example.com");
    }

    /**
     * 派生副本应保留内容并允许替换收件人。
     */
    @Test
    void toBuilderShouldCopyContentAndReplaceRecipients() {
        EmailMessage original = baseMessage()
                .to(List.of("first@example.com"))
                .cc(List.of("cc@example.com"))
                .priority(MailPriority.HIGH)
                .build();

        EmailMessage derived = original.toBuilder()
                .to(List.of("second@example.com"))
                .cc(List.of())
                .build();

        assertThat(derived.getTo()).containsExactly("second@example.com");
        assertThat(derived.getCc()).isEmpty();
        assertThat(derived.getSubject()).isEqualTo(original.getSubject());
        assertThat(derived.getPriority()).isEqualTo(MailPriority.HIGH);
        assertThat(original.getTo()).containsExactly("first@example.com");
    }

    private static EmailMessage.Builder baseMessage() {
        return EmailMessage.builder()
                .from("sender@example.com")
                .subject("Header test")
                .text("Body");
    }
}
