package com.peach.rocket.producer;

import com.peach.rocket.autoconfigure.PeachRocketProperties;
import com.peach.rocket.exception.MqException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.peach.rocket.context.DefaultMqHeaderResolver;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * 编码体积、UTF-8 Header 与业务 Key 的预算校验。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/13 00:00
 */
class MqProducerMessageGuardTest {
    /**
     * 验证拒绝保留头与敏感业务头。
     */
    @Test
    void rejectReservedOrSensitiveBusinessHeaders() {
        var properties = new PeachRocketProperties.Producer();
        for (String name : new String[]{"KEYS", "Authorization", "x-access-token", "PEACH_ROCKET_TRANSACTION_KEY"}) {
            assertThatThrownBy(() -> new DefaultMqHeaderResolver()
                    .resolve(Map.of(name, "test-value"))).isInstanceOf(MqException.class);
        }
        properties.setMaxHeaderBytes(8);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[]{1}, Map.of("KEYS", "x"),
                "large-business-key", properties)).isInstanceOf(MqException.class);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[]{1}, Map.of("KEYS", "x"),
                null, properties)).isInstanceOf(MqException.class);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[]{1},
                Map.of("Authorization", "secret"), null, properties)).isInstanceOf(MqException.class);
    }

    /**
     * 验证没有业务头时仍计算业务键开销。
     */
    @Test
    void shouldCountBusinessKeyWhenNoHeadersWereSupplied() {
        PeachRocketProperties.Producer props = new PeachRocketProperties.Producer();
        props.setMaxHeaderCount(0);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(
                new byte[]{1}, Map.of(), "business-id", props))
                .isInstanceOf(MqException.class).hasMessageContaining("count");
    }

    /**
     * 验证事务系统属性计入消息头预算。
     */
    @Test
    void transactionalSystemPropertyCountsTowardHeaderBudget() {
        PeachRocketProperties.Producer props = new PeachRocketProperties.Producer();
        assertDoesNotThrow(() -> MqProducerMessageGuard.validateTransaction(
                new byte[]{1}, Map.of("traceparent", "trace-1"), "order-1", "txn-1", props));

        props.setMaxHeaderCount(2);
        assertThatThrownBy(() -> MqProducerMessageGuard.validateTransaction(
                new byte[]{1}, Map.of("traceparent", "trace-1"), "order-1", "txn-1", props))
                .isInstanceOf(MqException.class).hasMessageContaining("count");

        props.setMaxHeaderCount(4);
        props.setMaxHeaderBytes(16);
        assertThatThrownBy(() -> MqProducerMessageGuard.validateTransaction(
                new byte[]{1}, Map.of(), null, "transaction", props))
                .isInstanceOf(MqException.class).hasMessageContaining("bytes");
    }

    /**
     * 验证拒绝超限的编码载荷。
     */
    @Test
    void shouldRejectOversizedEncodedPayload() {
        PeachRocketProperties.Producer props = new PeachRocketProperties.Producer();
        props.setMaxPayloadBytes(2);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[3], Map.of(), null, props))
                .isInstanceOf(MqException.class).hasMessageContaining("payload");
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(null, Map.of(), null, props))
                .isInstanceOf(MqException.class);
        assertDoesNotThrow(() -> MqProducerMessageGuard.validate(new byte[2], Map.of(), null, props));
    }

    /**
     * 验证按字节计算业务键和多字节头值。
     */
    @Test
    void shouldCountBusinessKeyAndMultibyteHeaderValues() {
        PeachRocketProperties.Producer props = new PeachRocketProperties.Producer();
        props.setMaxHeaderCount(1);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[]{1},
                Map.of("x-trace", "t"), "business-key", props))
                .isInstanceOf(MqException.class).hasMessageContaining("count");

        props.setMaxHeaderCount(4);
        props.setMaxHeaderBytes(6);
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[]{1},
                Map.of("a", "汉字"), null, props))
                .isInstanceOf(MqException.class).hasMessageContaining("bytes");
    }

    /**
     * 验证拒绝空白头名与空值。
     */
    @Test
    void shouldRejectBlankHeaderNamesAndNullValues() {
        PeachRocketProperties.Producer props = new PeachRocketProperties.Producer();
        assertThatThrownBy(() -> MqProducerMessageGuard.validate(new byte[]{1},
                Map.of(" ", "value"), null, props))
                .isInstanceOf(MqException.class).hasMessageContaining("header key");
    }
}
