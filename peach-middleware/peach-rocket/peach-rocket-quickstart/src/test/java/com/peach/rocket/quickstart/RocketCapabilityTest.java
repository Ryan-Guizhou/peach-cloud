package com.peach.rocket.quickstart;

import com.peach.rocket.annotation.MqConsumer;
import com.peach.rocket.annotation.MqEvent;
import com.peach.rocket.core.MqSendResult;
import com.peach.rocket.core.MqPublisher;
import com.peach.rocket.quickstart.config.InProcessMqPublisher;
import com.peach.rocket.quickstart.consumer.OrderCreatedConsumer;
import com.peach.rocket.quickstart.consumer.OrderPaidConsumer;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import com.peach.rocket.quickstart.event.OrderPaidEvent;
import com.peach.rocket.quickstart.example.ConsumeIdempotentExample;
import com.peach.rocket.quickstart.example.OrderOrderlyPublishExample;
import com.peach.rocket.quickstart.example.OrderPublishConsumeExample;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证订单发布-消费闭环、顺序 shardingKey 与内存消费幂等。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 19:00
 */
@SpringBootTest(properties = "quickstart.rocket.demo.enabled=false")
@ActiveProfiles("in-process")
class RocketCapabilityTest {

    private final OrderPublishConsumeExample publishConsumeExample;

    private final OrderOrderlyPublishExample orderlyPublishExample;

    private final ConsumeIdempotentExample idempotentExample;

    private final MqPublisher mqPublisher;

    /**
     * 使用上下文中的发布器核对普通、顺序和幂等消息的交付。
     */
    @Autowired
    RocketCapabilityTest(OrderPublishConsumeExample publishConsumeExample,
            OrderOrderlyPublishExample orderlyPublishExample,
            ConsumeIdempotentExample idempotentExample,
            MqPublisher mqPublisher) {
        this.publishConsumeExample = publishConsumeExample;
        this.orderlyPublishExample = orderlyPublishExample;
        this.idempotentExample = idempotentExample;
        this.mqPublisher = mqPublisher;
    }

    /**
     * 验证事件与消费者声明的路由。
     */
    @Test
    void shouldDeclareEventAndConsumerRoutes() {
        MqEvent created = OrderCreatedEvent.class.getAnnotation(MqEvent.class);
        MqEvent paid = OrderPaidEvent.class.getAnnotation(MqEvent.class);
        MqConsumer createdConsumer = OrderCreatedConsumer.class.getAnnotation(MqConsumer.class);
        MqConsumer paidConsumer = OrderPaidConsumer.class.getAnnotation(MqConsumer.class);

        assertThat(created).isNotNull();
        assertThat(created.topic()).isEqualTo("order");
        assertThat(created.tag()).isEqualTo("created");
        assertThat(paid).isNotNull();
        assertThat(paid.topic()).isEqualTo("order");
        assertThat(paid.tag()).isEqualTo("paid");
        assertThat(createdConsumer).isNotNull();
        assertThat(createdConsumer.topic()).isEqualTo("order");
        assertThat(createdConsumer.tag()).isEqualTo("created");
        assertThat(paidConsumer).isNotNull();
        assertThat(paidConsumer.topic()).isEqualTo("order");
        assertThat(paidConsumer.tag()).isEqualTo("paid");
    }

    /**
     * 验证订单创建事件只消费一次。
     */
    @Test
    void shouldPublishCreatedAndConsumeOnce() {
        MqSendResult result = publishConsumeExample.publishCreated(20001L);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.topic()).isEqualTo("order");
        assertThat(result.tag()).isEqualTo("created");
        assertThat(publishConsumeExample.consumedCreated()).hasSize(1);
        assertThat(publishConsumeExample.consumedCreated().get(0).orderId()).isEqualTo(20001L);
    }

    /**
     * 验证支付消息使用稳定分片键顺序投递。
     */
    @Test
    void shouldPublishPaidOrderlyWithStableShardingKey() {
        InProcessMqPublisher publisher = (InProcessMqPublisher) mqPublisher;
        publisher.reset();
        MqSendResult result = orderlyPublishExample.publishPaidOrderly(20002L);

        assertThat(result.isSuccess()).isTrue();
        assertThat(publisher.orderlyShardingKeys()).containsExactly("20002");
        assertThat(orderlyPublishExample.consumedPaid()).hasSize(1);
        assertThat(orderlyPublishExample.consumedPaid().get(0).orderId()).isEqualTo(20002L);
    }

    @Test
    void shouldRejectDuplicateConsumeAfterSuccess() {
        int processed = idempotentExample.consumeTwice("qs:rocket:test:idem:" + UUID.randomUUID());
        assertThat(processed).isEqualTo(1);
    }
}
