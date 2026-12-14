# 消息接入样例

## 业务事件与普通发送

业务模块依赖 peach-rocket-starter，构造器注入 com.peach.rocket.core.MqPublisher。事件片段来自 quickstart，使用 com.peach.rocket.annotation.MqEvent、java.math.BigDecimal 和 java.time.LocalDateTime。完整类型需按工程规范补充 Javadoc。

```java
@MqEvent(topic = "order", tag = "created", key = "#orderId")
public record OrderCreatedEvent(Long orderId, BigDecimal amount, LocalDateTime createdAt) {
}
```

在返回 MqSendResult 的业务方法内，orderId、amount 和 createdAt 来自当前业务事件。

```java
OrderCreatedEvent event = new OrderCreatedEvent(orderId, amount, createdAt);
MqSendResult result = mqPublisher.publish(event);
return result;
```

## 消费方法与失败传播

以下为自写的订单履约场景。消费类实现 MqMessageHandler<OrderCreatedEvent>，声明 @Component 与 @MqConsumer(topic = "order", tag = "created", consumerGroup = "order-fulfillment")。MqConsumer 来自 com.peach.rocket.annotation，Handler/Context 来自 com.peach.rocket.core。`fulfillmentService` 是通过构造器注入的业务服务。

```java
@Override
public void handle(OrderCreatedEvent message, MqConsumeContext context) {
    fulfillmentService.createIfMissing(message.orderId());
}
```

`createIfMissing` 是本场景的业务方法。假定每个订单只需一条履约记录，由数据库唯一约束和原子写入保证。已成功提交或确认目标记录已存在时允许返回，业务失败或提交失败须传播给消费框架。唯一冲突需确认确实命中同一业务键，不能把任意冲突都视为重复完成。consumerGroup 和业务键上线后保持稳定，同一订单允许产生多次同类副作用时，改用能唯一标识该次副作用的业务键。

## 延迟发送的具体构造

发布成功与消费完成发生在不同时间点，下游结果需通过业务状态或结果事件获取。下方根据 MqPublisher/MqDelay 接口编写，位于返回 MqSendResult 的方法；event 为上方事件，MqDelay 来自 com.peach.rocket.core，Duration 来自 java.time。

```java
return mqPublisher.publishDelay(event, MqDelay.duration(Duration.ofMinutes(1)));
```

MqDelayLevels 当前映射到经典延迟级别，Duration 向上匹配可用级别，不能承诺任意毫秒精度或超过支持上限。MqSendResult 位于 com.peach.rocket.core，调用方核对 isSuccess()/rawStatus()，发送异常也进入已有失败流程。

顺序消息使用 publishOrderly(event, String.valueOf(orderId))，同一业务顺序键保持稳定并匹配顺序消费模式。当前 RocketMqPublisher 不允许同时指定顺序键和延迟，也不支持异步/单向发送携带这两类参数；不能从接口可组合就推断实现支持。publishAsync 返回 CompletableFuture<MqSendResult>，需同时观察异常完成和结果中的 success，不能直接丢弃 Future。

Outbox 的 publishStandalone 明确不保证和业务事务原子提交。需要原子性时先核对实际 Store、数据源及事务上下文，再选择 publish 或事务消息及对应本地事务/回查实现；写入 Outbox 成功也不等于 Broker 已接收。

## 进阶发送与一致性场景

AdvancedPublishExample 展示显式 key / 发送预算、异步失败传播、同步延迟、无回执单向发送和事务发送。返回 Future 必须由调用方观察；单向不代表 Broker 确认。

OrderOutboxExample 与 OrderDemoDao 演示业务记录和 JDBC Outbox 同事务；部署示例表和 MQ JDBC 表，启用 JDBC 与 Outbox，通过 Spring 代理调用。Outbox 消息 ID 不是已投递确认，publishStandalone 不具有同业务事务原子性。

OrderTransactionHandler 是真实本地事务和持久化回查片段：同事务写订单及账本，查到已提交记录才 COMMIT；缺少证据返回 UNKNOWN。需要启用事务生产者和处理器，生产需对长期 UNKNOWN 建立补偿决策，不能用内存状态宣称持久一致性。
