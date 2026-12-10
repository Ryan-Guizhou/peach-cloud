# peach-rocket

[English](README.en-US.md) | 中文

RocketMQ 业务接入 Starter，提供统一发送、注解路由、动态消费者、消费幂等、事务消息、认证加密信封和 Outbox。生产验收尚未通过。控制流见 [Guide](../../docs/rocket-guide.md)。

## 接入

| 模块 | 职责 |
| --- | --- |
| peach-rocket-autoconfigure | 公共 API、默认实现、自动配置、SPI |
| peach-rocket-starter | 业务入口，聚合 RocketMQ Spring 和 Admin 运行依赖 |
| peach-rocket-jdbc | 显式可选的持久化幂等/Outbox，需要数据源与 DDL |
| peach-rocket-quickstart | 真实 Broker 接入示例与测试夹具 |

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-rocket-starter</artifactId>
</dependency>
```

开发最小配置（不具备生产持久化与安全基线）：

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer
peach:
  rocket:
    namespace: dev
    app-name: order-service
    topic:
      auto-create: false
```

预建当前命名对应的 `dev-biz-order`。用 `MqPublisher.publish(event)` 发布，事件可声明 `@MqEvent(topic="order", tag="created", key="#orderId")`；消费者实现 `MqMessageHandler<OrderCreatedEvent>` 并声明 `@MqConsumer(topic="order", tag="created", consumerGroup="order-created-consumer")`。注解 Key 只允许只读属性路径，运行时 `MqSendOptions.key` 是字面值。

## 生产边界

- 默认内存 Store 仅限开发；生产显式启用 `production=true`、持久化/fencing/续租 Store、ACL/TLS 和 AES_GCM_AAD 全量加密，禁止历史降级。Topic 由平台预建。
- 默认以稳定信封 `messageId` 为事件去重 ID；业务查询 Key 与 Broker 消息 ID 不替代事件 ID。业务副作用仍需唯一约束、状态机或下游幂等。
- Outbox 默认关闭；生产普通 publish 要求同 DataSource 业务事务，`publishStandalone` 显式独立发布。发送/数据库 ACK 不原子，始终 at-least-once；超时可能已经投递，单向发送无 Broker ACK。
- 普通顺序发送需稳定 shardingKey；生产拒绝顺序 Outbox 与广播。跨实例严格全局顺序 Unsupported。
- 有界编码、报文/Header/JSON、发送/消费准入与 Consumer 排空不替代实际容量和全发送路径停机演练。可靠记录成功才允许 SKIP；Replay 是程序化 SPI，未提供 HTTP 管理入口。
- Consumer Group 前缀默认开启环境隔离，首次部署前应确定组名及初始位点。严格模式是失败关闭保护，不等于外部环境验收通过。

## 调用

失败需要重试时向上传播，不要捕获后当成消费成功。`publishAsync` 超时或取消不能证明 Broker 没有收到消息，重发前按稳定事件身份核查。顺序发送只保证同一 shardingKey 的顺序。延迟秒数必须落在适配层和 Broker 支持的档位内。

事务消息把本地动作交给对应 payload 的 `MqTransactionHandler`。没有提交证据时返回 `UNKNOWN`，不要用线程内标志直接宣称 `ROLLBACK`。同一次业务动作不要同时走 Outbox 和事务消息。发送、认领、Outbox 和事务回查的控制流见 [Guide](../../docs/rocket-guide.md)。

可运行示例在 `peach-rocket-quickstart`。NameServer、生产者组和 `peach.rocket.*` 来自 Nacos，Topic 按命名策略预建。启用 JDBC 时部署 `MQ_OUTBOX_EVENT` 和 `MQ_CONSUME_RECORD`。一次启动只跑一个场景。

## 深入阅读

发送、消费、幂等、Outbox 和事务消息的控制流见 [Guide](../../docs/rocket-guide.md)。依赖版本以模块 POM 和当前 BOM 为准。
