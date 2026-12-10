---
name: using-peach-rocket
description: 发布或消费业务事件、接入顺序或延迟消息、事务消息和 Outbox 时使用，也用于修改 RocketMQ 适配及 Store。
---

# 使用 Peach Rocket

常用接入与细化场景见 [使用样例](references/patterns.md)，按当前目标读取。

在发布方或消费方模块核对 `peach-rocket-starter`。业务接入按下表选 `MqPublisher` 或 `@MqConsumer`，从对应事件与调用方确认 topic、tag 和业务键。

业务通过 `MqPublisher` 发送，以 `@MqConsumer + MqMessageHandler<T>` 消费；不要照搬其他项目的 MqProducer/AbstractMqConsumer 或原生 RocketMQ Spring 注解。

## 容易选错的边界

| 误区 | Peach 当前契约 |
| --- | --- |
| 异步/单向发送也能附带顺序或延迟参数 | `RocketMqPublisher` 会拒绝这些组合；顺序和延迟走对应同步入口 |
| Outbox 独立写入就与业务事务原子提交 | `MqOutboxPublisher.publishStandalone` 明确不保证该原子性，先确认真实事务边界 |
| 事务方法存在就能直接使用 | `publishTransaction` 需要已装配的事务 producer；缺失时抛出异常 |
| 消费处理器提交异步任务后返回即可 | 先核对 ACK/重试与真实业务完成时点，不能把业务失败留到消费返回之后 |
| 内置幂等 Store 就等于业务 Exactly-Once | 按至少一次投递设计，业务副作用仍须幂等；内存 Store 不能提供重启/多实例持久保证 |

## 按场景选择入口

| 当前目标 | 入口与必要判断 |
| --- | --- |
| 普通同步发送 | `publish(payload)`；默认路由由 `@MqEvent` 声明 |
| 单次覆盖路由/参数 | `publish(payload, MqSendOptions)`；不要改共享事件定义解决一次发送差异 |
| 异步发送 | `publishAsync`；处理 Future 的失败，不使用无人观察的异步结果 |
| 可不等待 Broker 确认 | `publishOneWay(payload, options)`；先确认业务能接受无回执 |
| 同一业务键顺序发送 | `publishOrderly(payload, shardingKey)`；同键路由不等于全局顺序，消费端也需核对模式 |
| 延迟发送 | `publishDelay(payload, MqDelay)`；支持范围按当前 MqDelay/producer 实现确认，不照搬外部档位表 |
| 事务消息 / 本地落库后可靠投递 | 先确定一致性边界，再分别查看 transaction 或 Outbox 契约，二者不混为一个开关 |
| 新消费者 | `@MqConsumer` + 具体 payload 的 `MqMessageHandler<T>`；核对 topic/tag/group、失败路径与幂等 |

## 核心不变量

- 业务依赖 starter 和 Peach 契约，事件路由、consumerGroup、版本与 shardingKey 保持稳定。
- 重试、重放、并发消费前核对重复扣减、外部调用和重复落库；发送返回成功不代表业务最终一致。
- 生产不把内存 `MqIdempotentStore` / `MqOutboxStore` 当持久化或集群保证；事务/Outbox 从源码核对提交顺序、领取与恢复路径。
- Topic 自动创建只用于受控环境；payload 加密走现有注解/策略/SPI，报文和秘密不整段输出。

业务接入和实现定位按需读 [usage.md](references/usage.md) 的对应章节。

## 完整示例入口

[家族 README](../../../peach-middleware/peach-rocket/README.md) 写依赖、调用和失败语义，控制流见 [Guide](../../../docs/rocket-guide.md)。可运行示例在 `peach-rocket-quickstart`，该目录不放 Markdown。profile 与 Nacos `peach-quickstart.yml` 见仓库根 README。业务接入仍使用原有能力属性前缀，不把示例开关复制到生产业务。Mock 只隔离测试，不能据此推断真实依赖已装配或已完成投递。

## 使用后增量自查

修改文件后、交付前，只对本次差异及直接关联契约逐项自查，跳过不涉及的条目。范围内问题直接修正；新增边界再确认。不生成例行证据清单，也不因此运行构建、测试、服务或全仓扫描。

- [ ] 核对本次事件 Topic/Tag/业务键、消费组、分片键和命名策略，事件身份在重试与重放时保持稳定。
- [ ] 发送路径检查回执/Future 异常、超时和无回执语义；延迟/顺序/异步组合符合实际支持范围，不吞失败。
- [ ] 沿消费到真实业务完成检查 ACK/重试时点、幂等及重复副作用；方法返回不早于需要确认的业务完成。
- [ ] Outbox 核对业务与 Store 同数据源、同活跃事务和代理入口；standalone、事务消息和普通发送没有混成同一保证。
- [ ] Store/事务变更检查持久化账本、认领令牌、fencing、续租、UNKNOWN 与补偿；不以内存状态宣称 exactly-once。
- [ ] 检查加密/认证要求、资源关闭和敏感日志；场景开关、Schema 前置与测试条件同步到根 docs 的模块手册。
