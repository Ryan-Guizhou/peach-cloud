---
name: using-peach-scheduler
description: 新增周期或后台调度任务、实现 JobHandler、接入任务执行与结果上报时使用，也用于修改调度控制面和执行 SDK。
---

# Peach Scheduler

常用接入与细化场景见 [使用样例](references/patterns.md)，按当前目标读取。

新增业务任务时在承载 Handler 的服务核对 `peach-scheduler-starter`，沿用稳定的 `@PeachJob` 标识并实现 `JobHandler`。同步核对控制面的目标服务与任务定义，通过现有执行链领取和上报。

先区分角色：`peach-scheduler` 是嵌入业务服务的执行侧 SDK/Provider/Transport；`peach-scheduled` 是任务定义、状态与调度控制面。不要把 Trigger 与业务 Handler 执行混在同一职责。

## 按场景选择入口

| 当前目标 | 入口与容易忽略的边界 |
| --- | --- |
| 增加业务任务 | 在目标业务服务定义 `@PeachJob` / `JobHandler`，参考 scheduler quickstart 的 job |
| 修改触发/计划 | `SchedulingProvider` / Quartz 与控制面，不把业务 Handler 放进触发职责 |
| 修改执行/重复投递 | 追 `PeachJobExecutor`、Claim/Lease，再到 Handler 与结果上报 |
| 修改跨服务命令/结果传输 | 先确认 Transport、Outbox 和幂等边界；仅真实修改 Rocket 协议时追加该领域资料 |

## 核心不变量

- Trigger 与 Execute 分离：调度引擎负责触发，业务 Handler 在目标业务服务执行。
- 执行命令在真正运行 Handler 前必须经过 Claim/Lease；重复 MQ 消息不能绕过 Claim 直接执行。
- Claim 不能替代业务幂等；At-Least-Once 场景下 Handler 对稳定业务键或 executionId 保持幂等。
- 执行结果上报、Outbox 和消费幂等不能宣称跨数据库/MQ Exactly-Once。
- Scheduler 阻塞 Handler 使用 `peach-virtual-thread` 的 `scheduler` 业务组时，必须尊重其并发、Pending、拒绝、取消和关闭语义。
- Quartz Provider 是调度实现，不成为业务数据事实源；控制面任务/执行状态仍由 Peach 侧模型治理。
- 新 Provider 实现现有 `SchedulingProvider` 等 SPI，保持稳定 providerId，并从源码核对 schedule/reschedule/pause/resume/delete/trigger 生命周期。

## 修改检查

执行链变化检查：command -> consumer -> `PeachJobExecutor` -> claim -> executor -> handler -> result reporter。

Transport 变化同时检查 `using-peach-rocket`；虚拟线程执行边界变化同时检查 `using-peach-virtual-thread`。只有真实跨领域修改才叠加第二个 Skill。


接入样例与排障入口仅按需读取 [usage.md](references/usage.md)。

## 完整示例入口

[家族 README](../../../peach-component/peach-scheduler/README.md) 写依赖和 Handler 写法，执行链路见 [Guide](../../../docs/scheduler-guide.md)。可运行示例在 `peach-scheduler-quickstart`，该目录不放 Markdown。profile 与 Nacos `peach-quickstart.yml` 见仓库根 README。业务接入仍使用原有能力属性前缀，不把示例开关复制到生产业务。Mock 只隔离测试，不能据此推断真实依赖已装配或已完成投递。

## 使用后增量自查

修改文件后、交付前，只对本次差异及直接关联契约逐项自查，跳过不涉及的条目。范围内问题直接修正；新增边界再确认。不生成例行证据清单，也不因此运行构建、测试、服务或全仓扫描。

- [ ] 核对本次任务标识、Handler、目标应用/实例与参数；Trigger 和 Execute 角色没有混合，登记和路由与控制面一致。
- [ ] 沿 command → consumer → executor → Claim/Lease → Handler → reporter 检查本次变动，重复命令没有绕过 Claim。
- [ ] 检查 JobResult、异常、超时与中断如何上报；失败不返回 success，业务幂等不由 Claim 替代。
- [ ] 检查 scheduler 执行组、真实退出、租约与结果 Outbox；未来结果或本机记录不能代替真实控制面完成。
- [ ] 核对真实发现/认证/JDBC/Broker 前置，测试桩未进入运行链；本次改动涉及的 Provider/Transport 生命周期与配置已同步。
