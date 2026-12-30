package com.peach.email.quickstart.config;

import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.EmailTransport;
import com.peach.email.core.SendResult;
import com.peach.email.router.ProviderRouter;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 注册内存 Mock 传输，避免 QuickStart 依赖真实 SMTP。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 16:40
 */
@Component
public class MockEmailTransportConfiguration {

    /**
     * 示例选择的邮件提供者名称。
     */
    public static final String PROVIDER_NAME = "mock";

    private final ProviderRouter providerRouter;
    private final MockEmailTransport mockEmailTransport = new MockEmailTransport();

    /**
     * @param providerRouter 提供商路由器
     */
    public MockEmailTransportConfiguration(ProviderRouter providerRouter) {
        this.providerRouter = providerRouter;
    }

    /**
     * 为示例注册模拟邮件提供者。
     */
    @PostConstruct
    public void registerMockProvider() {
        EmailContext context = new EmailContext("localhost", 25, false,
                "demo@example.com", "unused-placeholder", new Properties());
        providerRouter.register(PROVIDER_NAME, mockEmailTransport, context, 0);
    }

    /**
     * @return Mock 传输，供测试断言发送次数
     */
    public MockEmailTransport getMockEmailTransport() {
        return mockEmailTransport;
    }

    /**
     * 内存邮件传输：只记录发送次数，不落真实 SMTP。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/11 16:40
     */
    public static final class MockEmailTransport implements EmailTransport {

        private final AtomicInteger sendCount = new AtomicInteger();
        private final List<String> subjects = Collections.synchronizedList(new ArrayList<>());
        private final AtomicInteger lastToCount = new AtomicInteger();
        private final AtomicInteger lastCcCount = new AtomicInteger();
        private final AtomicInteger lastBccCount = new AtomicInteger();
        private final AtomicInteger lastAttachmentCount = new AtomicInteger();
        private final AtomicInteger lastInlineCount = new AtomicInteger();
        private volatile boolean lastHadHtml;

        @Override
        public String getName() {
            return PROVIDER_NAME;
        }

        @Override
        public SendResult send(EmailMessage emailMessage, EmailContext emailContext) {
            sendCount.incrementAndGet();
            if (emailMessage != null && emailMessage.getSubject() != null) {
                subjects.add(emailMessage.getSubject());
            }
            if (emailMessage != null && emailMessage.getTo() != null) {
                lastToCount.set(emailMessage.getTo().size());
            } else {
                lastToCount.set(0);
            }
            lastCcCount.set(emailMessage != null && emailMessage.getCc() != null
                    ? emailMessage.getCc().size()
                    : 0);
            lastBccCount.set(emailMessage != null && emailMessage.getBcc() != null
                    ? emailMessage.getBcc().size()
                    : 0);
            lastAttachmentCount.set(emailMessage != null && emailMessage.getAttachments() != null
                    ? emailMessage.getAttachments().size()
                    : 0);
            lastInlineCount.set(emailMessage != null && emailMessage.getInlineResources() != null
                    ? emailMessage.getInlineResources().size()
                    : 0);
            lastHadHtml = emailMessage != null
                    && emailMessage.getHtml() != null
                    && !emailMessage.getHtml().isBlank();
            return SendResult.success(PROVIDER_NAME, UUID.randomUUID().toString(), 1L);
        }

        public int getSendCount() {
            return sendCount.get();
        }

        public List<String> getSubjects() {
            return List.copyOf(subjects);
        }

        public int getLastToCount() {
            return lastToCount.get();
        }

        public int getLastCcCount() {
            return lastCcCount.get();
        }

        public int getLastBccCount() {
            return lastBccCount.get();
        }

        public int getLastAttachmentCount() {
            return lastAttachmentCount.get();
        }

        public int getLastInlineCount() {
            return lastInlineCount.get();
        }

        public boolean isLastHadHtml() {
            return lastHadHtml;
        }

        /**
         * 重置模拟通道记录的发送结果。
         */
        public void reset() {
            sendCount.set(0);
            subjects.clear();
            lastToCount.set(0);
            lastCcCount.set(0);
            lastBccCount.set(0);
            lastAttachmentCount.set(0);
            lastInlineCount.set(0);
            lastHadHtml = false;
        }
    }
}
