# Scheduler 接入与执行链导航

## 增加业务任务

1. 在承载任务的业务服务核对 `peach-scheduler-starter`。注册 Spring 管理的 `JobHandler`，通过 `@PeachJob` 声明稳定的 Handler 标识。
2. 在控制面的任务定义中对齐目标服务、Handler 标识与参数契约。沿用当前 Provider 和 Transport 的触发、Claim/Lease 和结果上报流程。
3. `execute(JobContext)` 内处理本次业务动作，并依据实际完成状态返回 `JobResult`。将业务失败交给既有执行链处理，避免捕获后无条件返回成功。
4. 按业务键或 executionId 处理重复执行，区分执行记录幂等和业务副作用幂等。长任务同时核对本次涉及的租约与取消边界。

样例根：`peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/`。

- Handler 定义：`job/DemoCleanupJob.java`；启动后等待真实控制面执行命令。
- Claim 使用现有 scheduled OpenFeign external；结果上报使用 Rocket/JDBC Outbox。DemoExecutionLeaseClient、DemoExecutionResultReporter 和编排 Runner 已移到 src/test，不作为真实接入入口。
- 命令消费：`rocket/DemoSchedulerExecutionConsumer.java`；只有修改消息契约时才展开 Rocket 领域资料。

## 修改框架或排障

- 任务定义/状态属于 `peach-scheduled` 控制面；先区分定义未生效、未触发、未领取、执行失败和结果未上报。
- 执行侧沿 command → consumer → PeachJobExecutor → Claim/Lease → executor → Handler → reporter 定位，不跳过 Claim 重复执行。
- 新 Provider 参考当前 SchedulingProvider 和 Quartz 实现，只核对所改生命周期；不把调度引擎存储改为业务事实源。
- Transport/Outbox 关注重复投递与结果恢复，虚拟线程关注业务组与取消/关闭；只追加真实跨领域边界所需资料。

排障以当前实现和可用证据为准，示例与本文不授权启动服务、运行任务或修改生产计划。
