package com.peach.email.idempotency;

import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.EmailTransport;
import com.peach.email.core.SendResult;
import com.peach.email.enums.MailFailureKind;
import com.peach.email.retry.SimpleRetryPolicy;
import com.peach.email.router.ProviderRouter;
import com.peach.email.service.MailClient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证同键并发邮件不会重复调用外部 SMTP。
 *
 * <p>使用内存假实现承载幂等状态，只验证 {@link MailClient} 的编排语义；
 * 真实跨实例原子性由 Redis 实现承担，不在本测试范围内。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 13:31
 */
class EmailAtomicIdempotencyTest {

    /**
     * 验证首次投递未结束时同键请求不能再次发送。
     */
    @Test
    void sameKeyMustNotSendTwiceWhileFirstCallIsInFlight() throws InterruptedException {
        ProviderRouter router = mock(ProviderRouter.class);
        EmailTransport transport = mock(EmailTransport.class);
        EmailContext context = mock(EmailContext.class);
        when(router.getProviderNames()).thenReturn(Set.of("primary"));
        when(router.orderByPriority(any())).thenReturn(List.of("primary"));
        when(router.getTransport("primary")).thenReturn(transport);
        when(router.getContext("primary")).thenReturn(context);
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(transport.send(any(), any())).thenAnswer(invocation -> {
            entered.countDown();
            if (!release.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Test SMTP timeout");
            }
            return SendResult.success("primary", "msg-1", 1L);
        });
        MailClient service = new MailClient(router, new InMemoryClaimStore(),
                new SimpleRetryPolicy(1, 0), "primary");
        EmailMessage message = message("business-key");
        AtomicReference<SendResult> first = new AtomicReference<>();
        Thread sender = Thread.ofVirtual().start(() -> first.set(service.sendAuto(message)));
        assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();
        SendResult parallel = service.sendAuto(message);
        assertThat(parallel.isSuccess()).isFalse();
        assertThat(parallel.getFailureKind()).isEqualTo(MailFailureKind.DELIVERY_UNKNOWN);
        release.countDown();
        sender.join(5_000L);
        assertThat(sender.isAlive()).isFalse();
        assertThat(first.get().isSuccess()).isTrue();
        assertThat(service.sendAuto(message).isSuccess()).isTrue();
        verify(transport, times(1)).send(any(), any());
    }

    /**
     * 验证无操作实现不具备去重能力，同键并发仍会重复投递。
     *
     * <p>该用例把兜底实现的真实边界写成断言，避免被误认为具备幂等保护。</p>
     */
    @Test
    void noOpStoreMustNotDeduplicate() {
        ProviderRouter router = mock(ProviderRouter.class);
        EmailTransport transport = mock(EmailTransport.class);
        EmailContext context = mock(EmailContext.class);
        when(router.getProviderNames()).thenReturn(Set.of("primary"));
        when(router.orderByPriority(any())).thenReturn(List.of("primary"));
        when(router.getTransport("primary")).thenReturn(transport);
        when(router.getContext("primary")).thenReturn(context);
        when(transport.send(any(), any())).thenReturn(SendResult.success("primary", "m", 1L));

        MailClient service = new MailClient(router, new NoOpIdempotencyStore(),
                new SimpleRetryPolicy(1, 0), "primary");
        EmailMessage message = message("no-op-key");

        service.sendAuto(message);
        service.sendAuto(message);

        verify(transport, times(2)).send(any(), any());
    }

    private static EmailMessage message(String key) {
        return EmailMessage.builder().from("sender@example.invalid")
                .to(List.of("receiver@example.invalid"))
                .subject("Test").text("Test").idempotencyKey(key).build();
    }

    /**
     * 最小内存幂等实现，仅用于验证编排语义。
     *
     * <p>只保证单 JVM 内同键互斥，不模拟容量、TTL 与租约过期。</p>
     */
    private static final class InMemoryClaimStore implements IdempotencyStore {

        private final ConcurrentMap<String, String> claims = new ConcurrentHashMap<>();

        private final ConcurrentMap<String, SendResult> sent = new ConcurrentHashMap<>();

        @Override
        public boolean exists(String key) {
            return sent.containsKey(key);
        }

        @Override
        public String tryClaim(String key) {
            if (sent.containsKey(key)) {
                return null;
            }
            String token = java.util.UUID.randomUUID().toString();
            return claims.putIfAbsent(key, token) == null ? token : null;
        }

        @Override
        public void markSent(String key, String claimToken, SendResult result) {
            sent.put(key, result);
            claims.remove(key, claimToken);
        }

        @Override
        public void markUnknown(String key, String claimToken) {
            claims.remove(key, claimToken);
        }

        @Override
        public void releaseClaim(String key, String claimToken) {
            claims.remove(key, claimToken);
        }
    }
}
