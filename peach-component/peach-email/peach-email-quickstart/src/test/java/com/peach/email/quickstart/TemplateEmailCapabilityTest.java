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
 * @CreateTime 2026/12/10 00:00
 */
@SpringBootTest(properties = "quickstart.email.demo.enabled=false")
class TemplateEmailCapabilityTest {

    private final TemplateManager templates;

    private final TemplateEmailExample example;

    private final MockEmailTransportConfiguration transport;

    /**
     * 从测试传输端读取渲染结果，核对模板管理与发送入口使用同一内容。
     */
    @Autowired
    TemplateEmailCapabilityTest(TemplateManager templates,
            TemplateEmailExample example,
            MockEmailTransportConfiguration transport) {
        this.templates = templates;
        this.example = example;
        this.transport = transport;
    }

    @Test
    void shouldEscapeUntrustedDisplayName() {
        String html = templates.renderById("quickstart-notice", Map.of("name", "<script>"));

        assertThat(html).contains("&lt;script&gt;").doesNotContain("<script>");
    }

    /**
     * 验证渲染后的模板经指定服务发送。
     */
    @Test
    void shouldSendRenderedTemplateThroughConfiguredService() {
        transport.getMockEmailTransport().reset();

        assertThat(example.send(UUID.randomUUID().toString(), "Peach").isSuccess()).isTrue();
        assertThat(transport.getMockEmailTransport().getSendCount()).isEqualTo(1);
        assertThat(transport.getMockEmailTransport().isLastHadHtml()).isTrue();
    }
}
