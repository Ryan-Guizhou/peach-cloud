package com.peach.email.schedule;

import com.peach.email.core.EmailMessage;
import com.peach.email.core.SendResult;
import com.peach.email.idempotency.NoOpIdempotencyStore;
import com.peach.email.retry.SimpleRetryPolicy;
import com.peach.email.router.ProviderRouter;
import com.peach.email.service.MailClient;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证定时发送的调度、取消与批量逐收件人结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
class MailSchedulingTest {

    /**
     * 延迟到达后应真正执行投递。
     */
    @Test
    void scheduledSendShouldRunAfterDelay() throws Exception {
        CountingRouter router = new CountingRouter();
        CountDownLatch delivered = new CountDownLatch(1);
        router.onSend = delivered::countDown;
        MailClient client = client(router, new InMemoryMailScheduler());

        client.sendAutoLater("task-1", message(), Duration.ofMillis(50));

        assertThat(delivered.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(router.sendCount.get()).isEqualTo(1);
    }

    /**
     * 取消后不应执行投递。
     */
    @Test
    void cancelledTaskMustNotRun() throws Exception {
        CountingRouter router = new CountingRouter();
        MailClient client = client(router, new InMemoryMailScheduler());

        client.sendAutoLater("task-cancel", message(), Duration.ofSeconds(5));
        assertThat(client.cancelScheduled("task-cancel")).isTrue();
        Thread.sleep(200);

        assertThat(router.sendCount.get()).isZero();
        assertThat(client.pendingScheduledCount()).isZero();
    }

    /**
     * 未装配调度器时应明确失败，而不是静默丢弃。
     */
    @Test
    void schedulingWithoutSchedulerMustFailExplicitly() {
        MailClient client = client(new CountingRouter(), null);

        assertThatThrownBy(() -> client.sendAutoLater("t", message(), Duration.ofSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MailScheduler");
    }

    /**
     * 非正延迟应被拒绝。
     */
    @Test
    void nonPositiveDelayMustBeRejected() {
        MailClient client = client(new CountingRouter(), new InMemoryMailScheduler());

        assertThatThrownBy(() -> client.sendAutoLater("t", message(), Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 批量发送应为每个收件人产生独立结果。
     */
    @Test
    void sendEachShouldProduceResultPerRecipient() {
        CountingRouter router = new CountingRouter();
        MailClient client = client(router, new InMemoryMailScheduler());
        EmailMessage message = EmailMessage.builder()
                .from("sender@example.com")
                .to(List.of("a@example.com", "b@example.com"))
                .cc(List.of("c@example.com"))
                .subject("Batch")
                .text("Body")
                .build();

        var result = client.sendEach(message, null);

        assertThat(result.total()).isEqualTo(3);
        assertThat(result.allSucceeded()).isTrue();
        assertThat(result.results())
                .extracting(item -> item.recipient())
                .containsExactly("a@example.com", "b@example.com", "c@example.com");
        assertThat(router.sendCount.get()).isEqualTo(3);
    }

    /**
     * 批量发送缺少收件人时应明确失败。
     */
    @Test
    void sendEachWithoutRecipientsMustFail() {
        MailClient client = client(new CountingRouter(), new InMemoryMailScheduler());
        EmailMessage message = EmailMessage.builder()
                .from("sender@example.com").subject("Empty").text("Body").build();

        assertThatThrownBy(() -> client.sendEach(message, "test"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static MailClient client(ProviderRouter router, MailScheduler scheduler) {
        return new MailClient(router, new NoOpIdempotencyStore(),
                new SimpleRetryPolicy(1, 0L), "test", scheduler);
    }    private static EmailMessage message() {
        return EmailMessage.builder()
                .from("sender@example.com")
                .to(List.of("receiver@example.com"))
                .subject("Scheduled")
                .text("Body")
                .build();
    }

    /**
     * 记录调用次数的测试路由，注册一个真实可路由的 provider。
     *
     * <p>{@code sendAuto} 会通过 transport 投递，因此统计发生在 transport 层。</p>
     */
    private static final class CountingRouter extends ProviderRouter {

        private final AtomicInteger sendCount = new AtomicInteger();

        private Runnable onSend = () -> {
        };

        CountingRouter() {
            register("test", new com.peach.email.core.EmailTransport() {
                @Override
                public String getName() {
                    return "test";
                }

                @Override
                public SendResult send(EmailMessage message,
                                       com.peach.email.core.EmailContext context) {
                    sendCount.incrementAndGet();
                    onSend.run();
                    return SendResult.success("test", "msg-" + sendCount.get(), 1L);
                }
            }, new com.peach.email.core.EmailContext("localhost", 25, false,
                    "user@example.com", "secret", new java.util.Properties()), 0);
        }
    }
}
