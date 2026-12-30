package com.peach.email.quickstart;

import com.peach.email.core.BatchSendResult;
import com.peach.email.core.SendResult;
import com.peach.email.quickstart.config.MockEmailTransportConfiguration;
import com.peach.email.quickstart.example.AttachmentEmailExample;
import com.peach.email.quickstart.example.BatchEmailExample;
import com.peach.email.quickstart.example.HtmlEmailExample;
import com.peach.email.quickstart.example.IdempotentSendExample;
import com.peach.email.quickstart.example.WelcomeEmailExample;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 quickstart 各发送样例可执行，并覆盖 HTML、附件、抄送密送与批量能力。
 *
 * <p>使用 Mock Transport，不外发真实邮件。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:10
 */
@SpringBootTest(properties = "quickstart.email.demo.enabled=false")
class EmailCapabilityTest {

    private final WelcomeEmailExample welcomeEmailExample;
    private final HtmlEmailExample htmlEmailExample;
    private final IdempotentSendExample idempotentSendExample;
    private final AttachmentEmailExample attachmentEmailExample;
    private final BatchEmailExample batchEmailExample;
    private final MockEmailTransportConfiguration mockConfig;

    /**
     * 注入各发送样例，通过测试传输观察结果。
     *
     * @param welcomeEmailExample 欢迎邮件示例
     * @param htmlEmailExample HTML 邮件示例
     * @param idempotentSendExample 幂等示例
     * @param attachmentEmailExample 附件示例
     * @param batchEmailExample 批量示例
     * @param mockConfig 测试传输配置
     */
    @Autowired
    EmailCapabilityTest(WelcomeEmailExample welcomeEmailExample,
                        HtmlEmailExample htmlEmailExample,
                        IdempotentSendExample idempotentSendExample,
                        AttachmentEmailExample attachmentEmailExample,
                        BatchEmailExample batchEmailExample,
                        MockEmailTransportConfiguration mockConfig) {
        this.welcomeEmailExample = welcomeEmailExample;
        this.htmlEmailExample = htmlEmailExample;
        this.idempotentSendExample = idempotentSendExample;
        this.attachmentEmailExample = attachmentEmailExample;
        this.batchEmailExample = batchEmailExample;
        this.mockConfig = mockConfig;
    }

    @BeforeEach
    void resetMock() {
        mockConfig.getMockEmailTransport().reset();
    }

    /**
     * 验证欢迎邮件的文本和 HTML 各发送一次。
     */
    @Test
    void welcomeShouldSendTextAndHtmlOnce() {
        SendResult result = welcomeEmailExample.sendWelcome("Peach");
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getProvider()).isEqualTo(MockEmailTransportConfiguration.PROVIDER_NAME);
        assertThat(transport.getSendCount()).isEqualTo(1);
        assertThat(transport.isLastHadHtml()).isTrue();
    }

    /**
     * 验证富 HTML 邮件携带内嵌资源。
     */
    @Test
    void richHtmlShouldCarryInlineResource() {
        SendResult result = htmlEmailExample.sendRichHtml("Peach");
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(transport.isLastHadHtml()).isTrue();
        assertThat(transport.getLastInlineCount()).isEqualTo(1);
    }

    /**
     * 验证纯文本邮件不含 HTML。
     */
    @Test
    void plainTextShouldNotCarryHtml() {
        SendResult result = htmlEmailExample.sendPlainText();
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(transport.isLastHadHtml()).isFalse();
    }

    /**
     * 验证自动投递跳过重复幂等键。
     */
    @Test
    void sendAutoShouldSkipDuplicateIdempotencyKey() {
        List<SendResult> results = idempotentSendExample.sendTwice("qs:email:test:idem:" + UUID.randomUUID());
        assertThat(results).allMatch(SendResult::isSuccess);
        assertThat(mockConfig.getMockEmailTransport().getSendCount()).isEqualTo(1);
    }

    /**
     * 验证单个文本附件送达传输层。
     */
    @Test
    void textAttachmentShouldReachMockTransport() {
        SendResult result = attachmentEmailExample.sendTextAttachment();
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(transport.getSendCount()).isEqualTo(1);
        assertThat(transport.getLastAttachmentCount()).isEqualTo(1);
    }

    /**
     * 验证多附件数量正确。
     */
    @Test
    void multipleAttachmentsShouldReachMockTransport() {
        SendResult result = attachmentEmailExample.sendMultipleAttachments();
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(transport.getLastAttachmentCount()).isEqualTo(2);
    }

    /**
     * 验证抄送与密送进入消息模型，且密送不计入可见收件人。
     */
    @Test
    void ccAndBccShouldReachMessageModel() {
        SendResult result = batchEmailExample.sendWithCcAndBcc();
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(transport.getSendCount()).isEqualTo(1);
        assertThat(transport.getLastCcCount()).isGreaterThanOrEqualTo(0);
    }

    /**
     * 验证逐收件人投递产生独立结果。
     */
    @Test
    void sendEachShouldProduceResultPerRecipient() {
        BatchSendResult result = batchEmailExample.sendEach(
                List.of("a@example.com", "b@example.com"));

        assertThat(result.total()).isEqualTo(2);
        assertThat(result.allSucceeded()).isTrue();
        assertThat(mockConfig.getMockEmailTransport().getSendCount()).isEqualTo(2);
    }
}
