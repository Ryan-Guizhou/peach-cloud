# Scheduler 接入样例

## Handler 声明与执行结果

业务服务依赖 peach-scheduler-starter。使用 com.peach.scheduler.annotation.PeachJob、com.peach.scheduler.core.JobHandler/JobContext/JobResult 和 Spring Component。下面依据 DemoCleanupJob 摘取声明与执行观察逻辑，AtomicInteger 来自 java.util.concurrent.atomic；Handler 名称在源类中通过 HANDLER_NAME 常量定义，本段展开为对应字符串。

```java
@Component
@PeachJob(value = "demoCleanupJob", description = "清理过期示例数据")
```

以上注解置于实现 JobHandler 的任务类。其方法片段如下。

```java
private final AtomicInteger executeCount = new AtomicInteger();
private volatile String lastExecutionId;

@Override
public JobResult execute(JobContext context) {
    lastExecutionId = context.executionId();
    executeCount.incrementAndGet();
    return JobResult.success();
}
```

演示通过状态观察证明 Handler 调用。实际任务在 execute 中执行注入的业务服务，按真实结果返回 JobResult。方法、字段和类的 Javadoc 按工程规范补齐，任务定义与 Handler 标识、目标服务和参数契约对齐。

## 细化场景

| 场景 | 接入决策 |
| --- | --- |
| 命令重复 | 经过 Claim/Lease，业务副作用继续按稳定键幂等 |
| 一批任务部分完成 | 以持久状态或进度实现重入 |
| 执行失败 | 沿现有 JobResult/异常与结果上报契约处理 |
| 长任务 | 同步核对租约、取消和真实完成时点 |

## 把业务完成状态转换为结果

以下为过期文件清理的业务样例，置于 `JobHandler.execute(JobContext)`。构造器注入业务自己的 `cleanupService`。`cleanupExpiredBatch` 是占位业务方法，从参数中取得经过校验的稳定批次标识，按批次记录清理进度并支持重入。其返回值表示这一批是否已经完成。

```java
if (!cleanupService.cleanupExpiredBatch(context.parameters())) {
    return JobResult.failure("CLEANUP_INCOMPLETE", "Cleanup did not finish");
}
return JobResult.success();
```

JobContext 的 executionId()/jobCode()/applicationName()/parameters()/attempt()/traceId() 都是当前 record 访问器。parameters() 是 JSON 字符串，先用模块已有 JSON 能力解析为目标模型并按真实入口校验，再执行业务；不输出原始参数或凭证。attempt 是当前尝试次数，不能充当稳定副作用幂等键；重新触发也可能有新 executionId，应结合业务对象或批次标识设计幂等。

当前 DefaultPeachJobExecutor 将 null 或 failure 结果标为失败，将抛出的执行异常转为失败上报；Handler 不应捕获未知异常并返回 success。结果码和英文摘要只保留必要且安全的信息。失败结果不自动证明存在业务重试，重试/补偿需沿控制面实际策略核对。

JobHandlerExecuteExample.executeOnce 直接调用 Handler，绕过 Claim/Lease 和执行器编排，只适用于本地演示。正常触发沿控制面命令和 PeachJobExecutor 执行；DemoExecutionLeaseClient、DemoExecutionResultReporter 不可作为生产租约或持久化结果保证。

## 真实控制面接入

[执行侧 README](../../../../peach-component/peach-scheduler/README.md) 与 `peach-scheduler-quickstart` 依赖现有 peach-scheduled-openfeign-external，通过 Nacos 服务发现接入控制面。命令交给 DemoSchedulerExecutionConsumer，再经 PeachJobExecutor 领取、执行与上报。配置 scheduler 业务组、真实 Broker 和 JDBC Outbox 表。Quartz Provider 管理触发，属于控制面角色；不要在业务 Handler 内直接重建调度控制流程。测试中的 Claim 桩、结果观察器不提供真实租约或投递保证。

真实执行侧同时需要现有 Same-Token 接入和服务发现负载均衡依赖；沿用目标控制面的认证属性，从 Nacos 提供，不关闭认证绕过接入问题。测试资源禁用 Nacos discovery 与 Redis，只使用显式测试夹具。
