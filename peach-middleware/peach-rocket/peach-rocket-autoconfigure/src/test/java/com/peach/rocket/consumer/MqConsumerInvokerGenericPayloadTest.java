package com.peach.rocket.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.rocket.annotation.MqConsumer;
import com.peach.rocket.autoconfigure.PeachRocketProperties;
import com.peach.rocket.codec.JacksonMqMessageCodec;
import com.peach.rocket.core.MqConsumeContext;
import com.peach.rocket.core.MqMessageEnvelope;
import com.peach.rocket.core.MqMessageHandler;
import com.peach.rocket.error.MqErrorHandler;
import com.peach.rocket.error.MqExceptionClassifier;
import com.peach.rocket.exception.MqException;
import com.peach.rocket.idempotent.MqIdempotentKeyResolver;
import com.peach.rocket.idempotent.MqIdempotentStore;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 消费器对继承关系和嵌套泛型 Payload 的解析回归测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/13 00:00
 */
class MqConsumerInvokerGenericPayloadTest {

    /**
     * 验证按继承的处理器类型还原列表载荷。
     */
    @Test
    void shouldDecodeListPayloadFromInheritedHandler() {
        PeachRocketProperties properties = new PeachRocketProperties();
        properties.getConsumer().setEnableIdempotent(false);
        JacksonMqMessageCodec codec = new JacksonMqMessageCodec(new ObjectMapper().findAndRegisterModules());
        MqConsumerInvoker invoker = new MqConsumerInvoker(codec,
                mock(MqIdempotentStore.class),
                mock(MqIdempotentKeyResolver.class),
                mock(MqErrorHandler.class),
                mock(MqExceptionClassifier.class), properties);
        MqMessageEnvelope<List<Payload>> envelope = MqMessageEnvelope.create(
                "msg-1", "orders", "created", "order-1", "app", List.class.getName(), 1,
                Map.of(), List.of(new Payload("p-1")), LocalDateTime.now());
        PayloadHandler handler = new PayloadHandler();

        MqConsumer declaration = mock(MqConsumer.class);
        when(declaration.consumerGroup()).thenReturn("orders-test");
        invoker.invoke(handler, "handler", codec.encode(envelope), declaration, "msg-1", 0,
                "orders", "created", "order-1");

        assertEquals("p-1", handler.received.get(0).id());
    }

    /**
     * 验证生产环境拒绝缺失可信路由的消息。
     */
    @Test
    void shouldRejectMissingTrustedBrokerRouteInProduction() {
        PeachRocketProperties properties = new PeachRocketProperties();
        properties.setProduction(true);
        properties.getConsumer().setEnableIdempotent(false);
        JacksonMqMessageCodec codec = new JacksonMqMessageCodec(new ObjectMapper().findAndRegisterModules());
        MqConsumerInvoker invoker = new MqConsumerInvoker(codec,
                mock(MqIdempotentStore.class), mock(MqIdempotentKeyResolver.class),
                mock(MqErrorHandler.class), mock(MqExceptionClassifier.class), properties);
        MqMessageEnvelope<List<Payload>> envelope = MqMessageEnvelope.create(
                "msg-2", "orders", "created", "order-2", "app", List.class.getName(), 1,
                Map.of(), List.of(new Payload("p-2")), LocalDateTime.now());
        MqConsumer declaration = mock(MqConsumer.class);

        assertThrows(MqException.class, () -> invoker.invoke(new PayloadHandler(), "handler",
                codec.encode(envelope), declaration, "msg-2", 0, null, null, null));
    }

    /**
     * 为消息转换或消费调用提供可识别的测试载荷。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/13 10:17
     */
    private record Payload(String id) {
    }

    /**
     * 声明由子类确定消息类型的消费契约。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/13 10:17
     */
    private abstract static class ParentHandler<T> implements MqMessageHandler<T> {
    }

    /**
     * 将父类的消费参数绑定到具体载荷类型。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/13 10:17
     */
    private static final class PayloadHandler extends ParentHandler<List<Payload>> {
        private List<Payload> received;

        @Override
        public void handle(List<Payload> message, MqConsumeContext context) {
            received = message;
        }
    }
}
