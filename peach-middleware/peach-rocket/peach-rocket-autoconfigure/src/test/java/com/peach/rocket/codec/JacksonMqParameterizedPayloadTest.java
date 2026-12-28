package com.peach.rocket.codec;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.rocket.core.MqMessageEnvelope;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * 泛型 Payload 编解码回归。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/13 00:00
 */
class JacksonMqParameterizedPayloadTest {

    /**
     * 验证嵌套泛型载荷保留类型。
     */
    @Test
    void shouldPreserveNestedGenericPayloadTypes() {
        JacksonMqMessageCodec codec = new JacksonMqMessageCodec(new ObjectMapper().findAndRegisterModules());
        MqMessageEnvelope<List<Payload>> envelope = MqMessageEnvelope.create(
                "event-1", "orders", "created", "1", "app", List.class.getName(), 1,
                Map.of(), List.of(new Payload("one")), LocalDateTime.now());

        MqMessageEnvelope<List<Payload>> restored = codec.decode(codec.encode(envelope),
                new TypeReference<List<Payload>>() { }.getType());

        assertInstanceOf(Payload.class, restored.payload().get(0));
        assertEquals("one", restored.payload().get(0).name());
    }

    /**
     * 为消息转换或消费调用提供可识别的测试载荷。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/13 10:10
     */
    private record Payload(String name) {
    }
}
