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

以下方法摘自 OrderCreatedConsumer，置于带 @Component、@MqConsumer(topic = "order", tag = "created", consumerGroup = "peach-rocket-quickstart-order-created") 的类中，类实现 MqMessageHandler<OrderCreatedEvent>。MqConsumer 来自 com.peach.rocket.annotation，Handler/Context 来自 com.peach.rocket.core。

```java
@Override
public void handle(OrderCreatedEvent message, MqConsumeContext context) {
    handled.add(message);
    log.info("consumed order created, orderId={}, messageId={}", message.orderId(), context.messageId());
}
```

handled 是 quickstart 的 CopyOnWriteArrayList<OrderCreatedEvent>，只用于观察，log 来自 @Slf4j。生产消费应替换成构造器注入的真实业务动作，不能用内存列表或一条成功日志代表持久化完成。仅在业务已完成或已确认重复完成时正常返回；可重试失败须传播，不能吞异常后确认成功。consumerGroup 使用业务自己的稳定标识，不复制 quickstart 的组名；幂等键按事件标识与副作用范围设计。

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
