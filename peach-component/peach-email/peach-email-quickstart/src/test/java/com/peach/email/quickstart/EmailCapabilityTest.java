package com.peach.email.quickstart;

import com.peach.email.core.SendResult;
import com.peach.email.quickstart.config.MockEmailTransportConfiguration;
import com.peach.email.quickstart.example.AttachmentEmailExample;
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
 * 验证 EmailSendService 欢迎邮件、幂等发送与附件能力（Mock Transport，不外发）。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:10
 */
@SpringBootTest(properties = "quickstart.email.demo.enabled=false")
class EmailCapabilityTest {

    private final WelcomeEmailExample welcomeEmailExample;

    private final IdempotentSendExample idempotentSendExample;

    private final AttachmentEmailExample attachmentEmailExample;

    private final MockEmailTransportConfiguration mockConfig;

    /**
     * 通过测试传输配置观察欢迎邮件、幂等发送和附件投递，避免外发。
     */
    @Autowired
    EmailCapabilityTest(WelcomeEmailExample welcomeEmailExample,
            IdempotentSendExample idempotentSendExample,
            AttachmentEmailExample attachmentEmailExample,
            MockEmailTransportConfiguration mockConfig) {
        this.welcomeEmailExample = welcomeEmailExample;
        this.idempotentSendExample = idempotentSendExample;
        this.attachmentEmailExample = attachmentEmailExample;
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
     * 验证自动投递跳过重复幂等键。
     */
    @Test
    void sendAutoShouldSkipDuplicateIdempotencyKey() {
        List<SendResult> results = idempotentSendExample.sendTwice("qs:email:test:idem:" + UUID.randomUUID());
        assertThat(results).allMatch(SendResult::isSuccess);
        assertThat(mockConfig.getMockEmailTransport().getSendCount()).isEqualTo(1);
    }

    /**
     * 验证附件交给模拟传输层。
     */
    @Test
    void attachmentShouldReachMockTransport() {
        SendResult result = attachmentEmailExample.sendGuide();
        MockEmailTransportConfiguration.MockEmailTransport transport = mockConfig.getMockEmailTransport();

        assertThat(result.isSuccess()).isTrue();
        assertThat(transport.getSendCount()).isEqualTo(1);
        assertThat(transport.getLastAttachmentCount()).isEqualTo(1);
    }
}
