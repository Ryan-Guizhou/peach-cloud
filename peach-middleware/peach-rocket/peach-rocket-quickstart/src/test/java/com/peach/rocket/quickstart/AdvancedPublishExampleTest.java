package com.peach.rocket.quickstart;

import com.peach.rocket.core.MqDelay;
import com.peach.rocket.core.MqPublisher;
import com.peach.rocket.core.MqSendOptions;
import com.peach.rocket.core.MqSendResult;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import com.peach.rocket.quickstart.example.AdvancedPublishExample;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住异步失败传播、延迟参数边界和专用延迟入口，测试不连接 Broker。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
class AdvancedPublishExampleTest {

    private final MqPublisher publisher = mock(MqPublisher.class);
    private final AdvancedPublishExample example = new AdvancedPublishExample(publisher);
    private final OrderCreatedEvent event = new OrderCreatedEvent(1L, BigDecimal.ONE,
            LocalDateTime.of(2026, 12, 10, 0, 0));

    /**
     * 验证异步回执失败向上传播。
     */
    @Test
    void shouldPropagateFailedAsyncReceipt() {
        MqSendResult failed = mock(MqSendResult.class);
        when(publisher.publishAsync(eq(event), any(MqSendOptions.class)))
                .thenReturn(CompletableFuture.completedFuture(failed));

        assertThatThrownBy(() -> example.publishAsync(event).join())
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectNonPositiveDelayBeforePublishing() {
        assertThatIllegalArgumentException().isThrownBy(() -> example.publishDelay(event, Duration.ZERO));
        verifyNoInteractions(publisher);
    }

    /**
     * 验证通过同步延迟入口发布。
     */
    @Test
    void shouldUseSynchronousDelayEntryPoint() {
        MqSendResult receipt = mock(MqSendResult.class);
        Duration delay = Duration.ofSeconds(10);
        when(publisher.publishDelay(event, MqDelay.duration(delay))).thenReturn(receipt);

        assertThat(example.publishDelay(event, delay)).isSameAs(receipt);
        verify(publisher).publishDelay(event, MqDelay.duration(delay));
    }
}
