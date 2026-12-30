package com.peach.email.service;

import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.EmailTransport;
import com.peach.email.core.SendResult;
import com.peach.email.core.TransportStatus;
import com.peach.email.enums.MailFailureKind;
import com.peach.email.idempotency.NoOpIdempotencyStore;
import com.peach.email.retry.SimpleRetryPolicy;
import com.peach.email.router.ProviderRouter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证提前校验可阻断投递，避免配置问题进入重试与故障转移链。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:10
 */
class MailPreflightTest {

    /**
     * 校验失败时不得尝试投递。
     */
    @Test
    void preflightFailureMustBlockDelivery() {
        AtomicInteger sendCount = new AtomicInteger();
        ProviderRouter router = routerWith(message -> {
            sendCount.incrementAndGet();
            return SendResult.success("p", "m", 1L);
        }, TransportStatus.unavailable(MailFailureKind.RETRYABLE_BEFORE_SEND, "unreachable", 3L));

        MailClient client = client(router);
        SendResult result = client.verifyAndSendAuto(message());

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getFailureKind()).isEqualTo(MailFailureKind.RETRYABLE_BEFORE_SEND);
        assertThat(result.getError()).contains("Preflight check failed");
        assertThat(sendCount.get()).isZero();
    }

    /**
     * 校验通过时应继续正常投递。
     */
    @Test
    void preflightSuccessMustContinueDelivery() {
        AtomicInteger sendCount = new AtomicInteger();
        ProviderRouter router = routerWith(message -> {
            sendCount.incrementAndGet();
            return SendResult.success("p", "m", 1L);
        }, TransportStatus.available(2L));

        SendResult result = client(router).verifyAndSendAuto(message());

        assertThat(result.isSuccess()).isTrue();
        assertThat(sendCount.get()).isEqualTo(1);
    }

    /**
     * 未注册的提供商应返回明确的永久失败，而不是抛出异常。
     */
    @Test
    void verifyUnknownProviderShouldFailExplicitly() {
        MailClient client = client(new ProviderRouter());

        TransportStatus status = client.verify("missing");

        assertThat(status.available()).isFalse();
        assertThat(status.failureKind()).isEqualTo(MailFailureKind.PERMANENT_BEFORE_SEND);
        assertThat(status.detail()).contains("not configured");
    }

    /**
     * 校验全部提供商应按已注册名称返回。
     */
    @Test
    void verifyAllShouldReportEveryProvider() {
        ProviderRouter router = routerWith(message -> SendResult.success("p", "m", 1L),
                TransportStatus.available(1L));

        assertThat(client(router).verifyAll()).containsOnlyKeys("p");
    }

    private static MailClient client(ProviderRouter router) {
        return new MailClient(router, new NoOpIdempotencyStore(),
                new SimpleRetryPolicy(1, 0L), "p");
    }

    private static ProviderRouter routerWith(java.util.function.Function<EmailMessage, SendResult> delegate,
                                             TransportStatus status) {
        ProviderRouter router = new ProviderRouter();
        router.register("p", new EmailTransport() {
            @Override
            public String getName() {
                return "p";
            }

            @Override
            public SendResult send(EmailMessage message, EmailContext context) {
                return delegate.apply(message);
            }

            @Override
            public TransportStatus verify(EmailContext context) {
                return status;
            }
        }, new EmailContext("localhost", 25, false, "u", "p", new Properties()), 0);
        return router;
    }

    private static EmailMessage message() {
        return EmailMessage.builder()
                .from("sender@example.com")
                .to(List.of("receiver@example.com"))
                .subject("Preflight")
                .text("Body")
                .build();
    }
}
