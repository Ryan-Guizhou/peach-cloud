# Peach Rocket 接入与实现导航

## 业务接入

1.  在实际发布或消费的模块核对 `peach-rocket-starter` 和当前应用的 MQ 配置。优先复用已有事件模型与路由。
2.  发布端用 `@MqEvent` 声明路由，构造器注入 `MqPublisher`。普通消息调用 `publish(event)` 并处理发送结果。需要顺序、延迟或业务事务关联时按 Skill 的场景表选对应入口。
3.  消费端注册 Spring Bean，使用 `@MqConsumer` 对齐 topic/tag，按业务职责确定 consumerGroup，实现 `MqMessageHandler<T>.handle(message, context)`。按实际处理结果确认或失败，使用能识别重复业务事件的幂等键。

发布失败接入调用方的异常或重试流程。发送返回后，下游消费可能仍未完成。业务需要最终处理结果时，沿已有状态查询或结果事件契约实现。消费侧先完成约定的业务持久化，再正常返回，将可重试失败交给当前消费框架处理。

在 `peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/`，普通发布看 `event/OrderCreatedEvent.java` 与 `example/OrderPublishConsumeExample.java`，消费看 `consumer/OrderCreatedConsumer.java`，顺序消息看 `example/OrderOrderlyPublishExample.java`。运行入口使用真实 Broker；进程内替代实现仅位于 src/test。业务代码不在同步发送后立即读取消费结果。

## 实现与排障

源码根：`peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/`（相对仓库根）。

当前问题

只查相关入口

需要回答

配置/开关/用户 Bean

`autoconfigure/PeachRocketProperties.java`、`PeachRocketAutoConfigure.java`、imports/metadata

属性绑定、条件装配、覆盖路径；启动条件不等于热刷新开关

路由/命名

`annotation/MqEvent.java`、`core/MqSendOptions.java` 与 producer 实际解析链

单次覆盖、默认路由、命名空间与事件版本是否兼容

消费/幂等

`consumer/DynamicRocketMqConsumerRegistrar.java`、`MqConsumerInvoker.java` 与 idempotent Store

注册、处理完成、异常/重试、认领与确认的先后

事务消息

`annotation/MqTransaction.java`、transaction 路径与 producer 装配

本地事务结果、Broker 回查与业务事务是否遵循同一契约

Outbox

`autoconfigure/PeachRocketOutboxAutoConfigure.java`、`outbox/MqOutboxPublisher.java`、Store/dispatcher/replay

与业务落库的事务关系、并发领取、恢复和重放；独立写入不代表原子提交

加密/编码/SPI

`codec/MqMessageCodec.java`、security 与对应装配

格式/版本/密钥来源兼容，不以重写协议代替扩展现有契约

## 修改范围

-   新配置同步实际属性、metadata、条件装配与受影响文档；值以当前源码为准，不复制外部项目 YAML。
-   新 Store 或 Provider 必须沿当前接口核对原子性、失败状态和资源生命周期，内存实现仅作语义参考。
-   路由、序列化、事务或公共 SPI 变更涉及未确认的兼容边界时先说明具体影响；不顺带更改部署治理。
-   排障先区分发送失败、订阅未注册、业务失败和重复投递，再沿对应链取证；没有运行证据就不报告投递/恢复已通过。
