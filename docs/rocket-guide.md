# peach-rocket

接入方式、最小配置和生产边界见 [家族 README](../peach-middleware/peach-rocket/README.md)。本文说明发送、消费、幂等、Outbox 和事务消息的控制流。生产验收尚未通过。

## 1. 模块边界

```text
quickstart → starter → autoconfigure
jdbc      → autoconfigure
```

autoconfigure 不依赖 jdbc。业务要持久化时显式加入 jdbc 并打开 `peach.rocket.jdbc.enabled`。JDBC 默认关闭。Store、编解码、路由、错误处理、密钥和指标都是 `@ConditionalOnMissingBean`，业务可以替换 Bean。

```mermaid
flowchart LR
    biz[业务服务]
    rocket[peach-rocket]
    rmq[RocketMQ NameServer / Broker]
    db[(MySQL MQ_* 表)]
    obs[peach-observability]

    biz -->|MqPublisher / MqOutboxPublisher| rocket
    rocket -->|RocketMQTemplate / PushConsumer| rmq
    rocket -->|jdbc.enabled 时| db
    obs -->|MqMetrics Bean| rocket
```

没有 HTTP 管理接口。重放是程序化的 `MqOutboxReplayService`。

持久化只有两张表，脚本在 `../sql/MQ_CONSUME_RECORD.sql` 和 `../sql/MQ_OUTBOX_EVENT.sql`：

- `MQ_CONSUME_RECORD`：唯一键 `(IDEMPOTENT_KEY, CONSUMER_GROUP)`。状态 `PROCESSING` / `SUCCESS` / `FAILED`。`OWNER_TOKEN` 与 `LEASE_UNTIL` 做认领隔离。
- `MQ_OUTBOX_EVENT`：`MESSAGE_ID` 唯一。状态 `INIT`、`SENDING`、`SENT`、`RETRY`、`FAILED`。载荷是 Base64 信封。

## 2. 线协议与命名

业务对象先变成 `MqMessageEnvelope`：稳定 `messageId`、路由、生产者应用、载荷类型、版本、头和加密元数据。消费端按同一模型解码。

默认幂等键是 `event:` 加上信封 `messageId`。Broker 消息 ID 会在重投时变化，不能当作业务去重 ID。

`peach.rocket.namespace` 是环境前缀，例如 `dev-biz-order`。`@MqEvent.topic` 写业务名，不要自己拼前缀，除非关闭 `naming.auto-prefix-env`。以 `%` 开头的名字会被当成原生 Broker namespace；生产模式拒绝把 `%` 写进业务 Topic 或 Group。

`@MqEvent.key` 若以 `#` 开头，只接受只读属性路径。`MqSendOptions.key` 是字面量，不走表达式。

发送和消费日志把业务 Key 打成 `key=redacted`。指标标签只用内部低基数枚举，不使用消息 ID、业务键或 Topic。

## 3. 同步发送

`publish` 的顺序：

1. 补默认超时，拒绝超过 60000ms。
2. 解析最终 Topic、Tag、Key，并按命名规则加环境前缀。
3. `shardingKey` 与 delay 同时存在时拒绝。
4. 先拿发送配额，再在编码配额内构造信封。编码发生在 Broker I/O 之前，配额在发送结束或抛错时释放。
5. 校验载荷、Header 和 Key 预算。业务 Key 写到消息属性，并放在自定义 Header 之后，避免被覆盖。
6. 有 `shardingKey` 走顺序发送，有 delay level 走延迟发送，否则同步发送。
7. 只有 `SendStatus.SEND_OK` 算成功。`publishOneWay` 没有 Broker ACK。

异步发送和单向发送拒绝 `shardingKey` 与 delay。事务发送同样拒绝这两项。

`security.enabled=true` 时用 `AES_GCM_AAD` 替换普通 Jackson 编解码，并用信封字段做 AAD。`ConfigMqKeyProvider` 只按 keyId 取 16/24/32 字节密钥，不回退到无名密钥。

## 4. 动态消费与幂等租约

启动时扫描容器里的 `MqMessageHandler`：

- 数量不得超过 `max-dynamic-consumers`。
- 规范化后的 consumer group 在本进程内不可重复。
- 生产或要求持久幂等时禁止广播。
- 生产禁止 `idempotent = false`。
- 任一 Consumer 启动失败会关闭已启动实例。

位点默认 `CONSUME_FROM_LAST_OFFSET`，只有配置写成 `FIRST_OFFSET` 才从头消费。

一次消费的顺序固定：

1. 按 Handler 泛型解码信封。
2. 调用方传入的 Broker topic/tag/key 必须与信封一致。生产还要求信封路由等于该 Consumer 的订阅。
3. 消费上下文的 messageId 使用信封 ID。
4. 幂等开启时 `claim`。已经成功则直接返回；不是新获得的认领则抛出“正在处理”，让 RocketMQ 稍后重试。
5. 生产且启用幂等时必须有租约续期。Handler 执行期间持有租约，返回前检查租约仍然有效。
6. `markSuccess` 发生在 Handler 返回之后。Handler 已完成而 ACK 失败时不释放认领，异常继续抛出。
7. Handler 未完成时 `markFailed`，再分类。默认分类是 `RETRY`。`SKIP` 只有在失败记录成功落库后才吞掉异常，否则继续抛出。

JDBC 认领先插入 `PROCESSING` 和 owner token。唯一键冲突后再尝试接手 `FAILED`、已过期的 `PROCESSING`，或已过保留期的 `SUCCESS`。接手条件带旧状态，避免覆盖另一个仍有效的 owner。更新行数不是 1 就视为过期认领。

```mermaid
stateDiagram-v2
    [*] --> ACQUIRED: claim 插入或接手过期行
    ACQUIRED --> SUCCEEDED: Handler 成功且 markSuccess
    ACQUIRED --> FAILED: Handler 失败且 markFailed
    SUCCEEDED --> [*]: 未过期的重复投递直接返回
    FAILED --> ACQUIRED: 租约外重试再次 claim
    ACQUIRED --> IN_PROGRESS: 另一所有者仍持有租约
```

停机先关准入、等待 in-flight，再按相反顺序关闭 Consumer。排空超时只记录警告，不证明回调已经结束。

框架保证的是同一信封 ID 在同一 consumer group 里只进入一次 Handler。业务副作用仍要自己的唯一约束或幂等。

## 5. Outbox

`MqOutboxPublisher` 不直接调用 Broker。它解析路由、编码信封、做与直发相同的预算校验，然后把信封和业务事务一起提交。返回值是信封 `messageId`。

JDBC `save` 要求当前线程有事务，且事务资源就是这个 `JdbcTemplate` 的 DataSource。`saveStandalone` 不要求业务事务，但如果当前事务属于另一个 DataSource，仍然拒绝。生产模式或要求事务时，非 standalone 保存必须看到本库事务。

投递器每轮最多处理 `batchSize` 条，每次认领 1 条：

1. 发送前续租。续租失败就放弃这条，不再发送。
2. 超时必须大于 0，且小于 Outbox 租约。
3. 只有 `SEND_OK` 才标记已发送。Broker 已确认但数据库 ACK 失败时，不把行打成发送失败，只记录 ACK 失败，等租约回收后重试。消费端必须容忍重复。
4. Broker 没确认时才标记失败。重试次数达到上限后进入 `FAILED`。

顺序或延迟消息强制串行。生产模式拒绝带 `shardingKey` 的 Outbox。

```mermaid
stateDiagram-v2
    [*] --> INIT: 与业务事务一起提交
    INIT --> SENDING: claimPending
    RETRY --> SENDING: 到达下次重试时间
    SENDING --> SENT: SEND_OK 且数据库确认
    SENDING --> RETRY: Broker 未确认
    SENDING --> FAILED: 重试达到上限
    SENDING --> SENDING: Broker 已确认但数据库确认失败，租约到期后重新认领
```

扫描间隔默认 2000ms。

## 6. 事务消息

`publishTransaction` 要求事务生产者已启动，并且存在与最终 Topic/Tag 匹配的 `MqTransactionHandler`（精确 tag 或 `*`）。单条消息不能覆盖超时，超时只认生产者默认超时。

半消息发送成功后执行本地事务。业务返回 `COMMIT`、`ROLLBACK` 或其他结果。其他结果以及任何运行时异常都映射成 `UNKNOW`，交给 Broker 回查，不在不确定时提交或回滚。回查用消息属性 `PEACH_ROCKET_TRANSACTION_KEY` 找回处理器再解码信封。找不到处理器同样返回 `UNKNOW`。

事务消息不写 Outbox 表。需要“数据库事务提交了就一定能发出去”时用 Outbox。需要“本地事务成败决定半消息提交或回滚”时用事务消息。两条路径不要叠在同一次发送上。

## 7. 生产严格模式

`production=true` 或显式要求持久化时，Store 必须同时持久、支持 owner fencing 和支持租约续期，否则启动失败。严格模式会拒绝内存 Store、明文降级和广播。要打开的开关、Topic 预建和加密要求见家族 README 的生产边界。严格模式不等于外部环境验收已经通过。
