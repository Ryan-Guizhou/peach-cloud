# peach-scheduler

执行侧接入、依赖和 Handler 写法见 [家族 README](../peach-component/peach-scheduler/README.md)。控制面任务定义、页面和执行历史在 `peach-scheduled`。本文说明执行链路、Provider SPI、SQL 和排障。

生产语义是 At-Least-Once，加上 JDBC Claim 和业务幂等，不是 Exactly-Once。

## 1. 执行链路

```text
控制面 Outbox → RocketMQ scheduler-execute-{app}
  → 业务 @MqConsumer
  → PeachJobExecutor.execute()
  → ExecutionLeaseClient.claim(executionId)
  → VirtualExecutorRegistry / scheduler group
  → @PeachJob JobHandler
  → ExecutionResultReporter → scheduler-execution-result
```

图源：

- `../peach-component/peach-scheduler/docs/architecture/architecture.mmd`
- `../peach-component/peach-scheduler/docs/architecture/execution-flow.mmd`
- `../peach-component/peach-scheduler/docs/architecture/peach-scheduler-architecture.drawio`
- `../peach-scheduled/docs/architecture/peach-scheduler-platform.drawio`

Claim 失败则丢弃本次命令，不执行 Handler。重复 MQ 消息在 Claim 阶段被挡住。Claim 覆盖不了“已经执行但结果丢失”，Handler 仍要按 `executionId` 或稳定业务键幂等。

Trigger 与 Execute 分离：Quartz 只在控制面触发，业务 Handler 在业务服务执行。命令 topic、`application-name`、虚拟线程组和日志字段的接入约定见家族 README。

## 2. JDBC 认领

`peach.scheduler.rocket.require-jdbc=true` 时强制 JDBC Outbox 和消费幂等，禁止内存实现。最终仍装配内存 Store 时启动失败。

发送端通过 `MqOutboxStore.claimPending()` 获得带本批令牌的认领，并且只能用 `markSent(claim)` / `markFailed(claim)` 更新状态。JDBC 实现每批使用唯一 `CLAIMED_BY`，认领和回收查询每批最多 500 条。旧执行者的 ACK 或 FAIL 不能覆盖新认领。历史无令牌的按消息 ID 更新只为接口兼容保留，可靠生产发件箱不要继续调用。

发送成功但确认失败时仍可能重复投递。

## 3. Provider SPI

新增调度引擎时实现 `SchedulingProvider`。`getProviderId()` 使用稳定字符串，不是封闭枚举。

Quartz 实现的边界：

- `PEACH_SCHEDULER_*` 是事实源，`QRTZ_*` 只是运行时投影。
- Quartz Job 只调用 `ScheduleTriggerHandler`，不直接执行业务 Handler。

推荐独立模块 `peach-scheduler-provider-{name}/`，并通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 注册。

Handler 不得依赖 Quartz API，也不得动态执行页面传入的 class、method、SpEL、Shell 或 SQL。

## 4. SQL

脚本在仓库根目录 `../sql`，说明见 `../sql/README.md`。

| 脚本 | 用途 |
| --- | --- |
| `MQ_OUTBOX_EVENT.sql` | 执行命令和结果的可靠发送 |
| `MQ_CONSUME_RECORD.sql` | 业务侧 MQ 消费幂等 |
| `PEACH_SCHEDULER_*.sql`、`QRTZ_MYSQL.sql` | 控制面事实表和 Quartz 投影 |

## 5. 排障

| 现象 | 检查 | 处理 |
| --- | --- | --- |
| `PeachJobExecutor` 未创建 | 是否缺少 `ExecutionLeaseClient`、`ExecutionResultReporter` 或 `VirtualExecutorRegistry`，或 Scheduler 自动配置早于虚拟线程注册中心 | 补齐 virtual-thread、Feign 和 Rocket 依赖，并配置 `scheduler` 组。Starter 排在 `PeachVirtualThreadAutoConfiguration` 之后 |
| Claim 始终失败 | 控制面 execution 状态、Same-Token、`applicationName` 是否一致 | 核对 Feign 目标 `peach-scheduler` 与内部接口 |
| Handler 未出现在控制面白名单 | `peach.scheduler.executor.application-name` 和 Feign 注册 | 检查 `peach-scheduled-openfeign-external` 与 `/internal/scheduler/handlers/register` |
| 重复执行业务副作用 | 只依赖 Claim | 在 Handler 内按 `executionId` 做幂等 |
| 启动因持久化失败 | `require-jdbc=true` 但没有 JDBC 表或 Bean | 执行 `MQ_*.sql`，并确认没有使用内存 Store |
| 消费不到消息 | Topic 是否与 `scheduler-execute-{app}` 完全一致 | 对照 `SchedulerConstants.executionTopic()` 修正 `@MqConsumer` |
