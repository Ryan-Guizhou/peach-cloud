package com.peach.email.quickstart;

import com.peach.email.quickstart.config.MockEmailTransportConfiguration;
import com.peach.email.quickstart.example.TemplateEmailExample;
import com.peach.email.template.TemplateManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 守住 SPI 模板解析、HTML 转义及模板发送调用，测试不向真实 SMTP 外发。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10
 */
@SpringBootTest(properties = "quickstart.email.demo.enabled=false")
class TemplateEmailCapabilityTest {

    @Autowired
    private TemplateManager templates;

    @Autowired
    private TemplateEmailExample example;

    @Autowired
    private MockEmailTransportConfiguration transport;

    @Test
    void shouldEscapeUntrustedDisplayName() {
        String html = templates.renderById("quickstart-notice", Map.of("name", "<script>"));

        assertThat(html).contains("&lt;script&gt;").doesNotContain("<script>");
    }

    @Test
    void shouldSendRenderedTemplateThroughConfiguredService() {
        transport.getMockEmailTransport().reset();

        assertThat(example.send(UUID.randomUUID().toString(), "Peach").isSuccess()).isTrue();
        assertThat(transport.getMockEmailTransport().getSendCount()).isEqualTo(1);
        assertThat(transport.getMockEmailTransport().isLastHadHtml()).isTrue();
    }
}
