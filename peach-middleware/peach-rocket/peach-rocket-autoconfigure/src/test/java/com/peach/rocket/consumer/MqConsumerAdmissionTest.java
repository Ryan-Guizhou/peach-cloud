package com.peach.rocket.consumer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 有界消费准入及排空测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/13 00:00
 */
class MqConsumerAdmissionTest {

    /**
     * 验证限制在途数量且处理完成后释放。
     */
    @Test
    void shouldLimitInflightAndReleaseAfterHandlerCompletion() {
        MqConsumerAdmission admission = new MqConsumerAdmission(1, Duration.ZERO);
        admission.open();

        assertTrue(admission.tryEnter());
        assertFalse(admission.tryEnter());
        assertFalse(admission.awaitDrained(Duration.ZERO));

        admission.leave();
        assertTrue(admission.awaitDrained(Duration.ZERO));
        assertTrue(admission.tryEnter());
        admission.leave();
    }

    /**
     * 验证停机时拒绝新消息并保留在途工作。
     */
    @Test
    void shouldRejectNewMessagesAfterStopWithoutDroppingActiveWork() {
        MqConsumerAdmission admission = new MqConsumerAdmission(1, Duration.ZERO);
        admission.open();
        assertTrue(admission.tryEnter());

        admission.close();
        assertFalse(admission.tryEnter());
        assertFalse(admission.awaitDrained(Duration.ZERO));

        admission.leave();
        assertTrue(admission.awaitDrained(Duration.ZERO));
        admission.open();
        assertTrue(admission.tryEnter());
        admission.leave();
    }

    /**
     * 验证拒绝非法容量与负等待时长。
     */
    @Test
    void shouldNotAcceptInvalidCapacityOrNegativeWait() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new MqConsumerAdmission(0, Duration.ZERO));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new MqConsumerAdmission(1, Duration.ofMillis(-1)));
    }
}
