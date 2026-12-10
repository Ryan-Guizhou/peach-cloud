# peach-scheduler

[English](README.en-US.md) | 中文

- 最后更新时间：2026-09-11
- artifactId：`peach-scheduler`
- 类型：定时任务执行侧组件（SDK + Provider SPI + RocketMQ Transport）
- 适用版本：Java 21、Spring Boot 3.5.4

## 模块定位

`peach-component/peach-scheduler` 是 Peach Cloud 分布式定时任务的**执行侧组件**。业务微服务通过它注册 `@PeachJob` Handler、消费控制面下发的执行命令、Claim 租约后执行业务逻辑，并回传结果。

**本组件提供：**

- 业务任务 SDK（`@PeachJob`、`JobHandler`、`PeachJobExecutor`）
- 调度 Provider SPI 与 Quartz 默认实现
- RocketMQ 执行命令/结果传输与 JDBC Outbox/消费幂等适配
- 基于 `peach-virtual-thread` 的业务 Handler 阻塞 IO 执行隔离
- `peach-scheduler-starter` 聚合依赖

**本组件不提供：**

- 任务定义、执行历史、页面 API、状态机与人工审计（由根目录 `peach-scheduled` 控制面负责）
- Exactly-Once 语义；生产可靠性为 `At-Least-Once + JDBC Claim + 业务幂等`

与 `peach-scheduled` 的关系：

| 模块 | 角色 |
| --- | --- |
| `peach-scheduler` | 嵌入业务服务的执行 SDK |
| `peach-scheduled` | 独立部署的调度控制面服务 |

## 目录结构

```text
peach-component/peach-scheduler/
├── peach-scheduler-core/              # 契约、注解、SPI 接口
├── peach-scheduler-autoconfigure/     # 自动配置、默认执行器
├── peach-scheduler-provider-quartz/   # Quartz SchedulingProvider
├── peach-scheduler-transport-rocket/  # RocketMQ + JDBC 持久化
├── peach-scheduler-starter/           # 业务接入 starter
├── peach-scheduler-quickstart/           # 真实执行侧接入示例
└── docs/architecture/                 # 架构图源文件
```

## 子模块

| 子模块 | 职责 |
| --- | --- |
| `peach-scheduler-core` | `@PeachJob`、`JobHandler`、`JobRegistry`、Provider/Dispatcher/Transport 契约 |
| `peach-scheduler-autoconfigure` | `PeachSchedulerAutoConfiguration`、Handler 扫描注册、`DefaultPeachJobExecutor` |
| `peach-scheduler-provider-quartz` | `QuartzSchedulingProvider`、Quartz 触发桥接（主要用于控制面） |
| `peach-scheduler-transport-rocket` | 执行结果 Outbox、`SchedulerJdbcMqOutboxStore`、`SchedulerJdbcMqIdempotentStore` |
| `peach-scheduler-starter` | 聚合 `autoconfigure` + `transport-rocket` |
| `peach-scheduler-quickstart` | 真实控制面、Handler / Claim / 执行与结果上报接入 |

JDBC 认领令牌、每批 500 条上限和重复投递见 [Guide](../../docs/scheduler-guide.md)。生产可靠性仍是 At-Least-Once，加上 JDBC Claim 和业务幂等。

## 核心对象

| 对象 | 说明 |
| --- | --- |
| `@PeachJob` | 声明 Handler 名称与描述，注册到 `JobRegistry` |
| `JobHandler` | 业务任务入口，接收 `JobContext`，返回 `JobResult` |
| `PeachJobExecutor` | 执行编排：校验 → Claim → 虚拟线程组提交 → 结果上报 |
| `ExecutionLeaseClient` | 向控制面抢占 execution 租约（生产由 Feign 实现） |
| `ExecutionResultReporter` | 上报执行结果到 RocketMQ Outbox |
| `SchedulingProvider` | 调度引擎 SPI（schedule/reschedule/pause/resume/delete/trigger） |
| `JobDispatcher` | 控制面将 execution 分发给业务服务的 SPI |

## 快速接入

### Maven 依赖

业务服务生产接入通常需要：

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-scheduler-starter</artifactId>
</dependency>
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-virtual-thread-starter</artifactId>
</dependency>
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-rocket-starter</artifactId>
</dependency>
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-scheduled-openfeign-external</artifactId>
</dependency>
```

`peach-scheduled-openfeign-external` 提供 Claim 与 Handler 注册 Feign 客户端；`peach-virtual-thread-starter` 提供 `scheduler` 分组执行器。

### 配置示例

```yaml
spring:
  application:
    name: order-service

peach:
  scheduler:
    enabled: true
    rocket:
      require-jdbc: true
    executor:
      application-name: ${spring.application.name}
      default-timeout-ms: 1800000
  virtual-thread:
    enabled: true
    groups:
      scheduler:
        max-concurrency: 16
        max-pending: 200
        backpressure: REJECT
  rocket:
    enabled: true
    app-name: ${spring.application.name}
    consumer:
      dynamic-register: true
      enable-idempotent: true
    outbox:
      enabled: true
    topic:
      auto-create: false
```

### 实现 Handler

```java
@Indexed
@Component
@PeachJob(value = "orderTimeoutCloseJob", description = "关闭超时未支付订单")
public class OrderTimeoutCloseJob implements JobHandler {

    @Override
    public JobResult execute(JobContext context) {
        // 基于 context.getExecutionId() 或稳定业务键做幂等
        return JobResult.success();
    }
}
```

### 声明 MQ Consumer

`@MqConsumer` 的 topic 必须是静态注解值。Topic 规则：`scheduler-execute-{spring.application.name}`。

```java
@Component
@MqConsumer(topic = "scheduler-execute-order-service",
        tag = "execute", consumerGroup = "order-service-executor", idempotent = true)
public class SchedulerExecutionConsumer implements MqMessageHandler<JobExecutionCommand> {

    private final PeachJobExecutor executor;

    public SchedulerExecutionConsumer(PeachJobExecutor executor) {
        this.executor = executor;
    }

    @Override
    public void handle(JobExecutionCommand message, MqConsumeContext context) {
        executor.execute(message);
    }
}
```

参考：`peach-scheduler-quickstart` 中的 `DemoSchedulerExecutionConsumer`。

可运行示例在 `peach-scheduler-quickstart` 的 `DemoSchedulerExecutionConsumer`。它依赖真实控制面、Broker 和 JDBC Outbox 表，不使用 Claim 桩代替租约。

## 配置说明

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `peach.scheduler.enabled` | `true` | 是否启用执行器自动配置 |
| `peach.scheduler.executor.application-name` | 无 | 必须与控制面任务定义中的 `applicationName` 一致 |
| `peach.scheduler.executor.instance-id` | 运行时生成 | 执行器实例标识，Claim 时上报 |
| `peach.scheduler.executor.default-timeout-ms` | `1800000` | Handler 未指定超时时的默认等待毫秒数 |
| `peach.scheduler.executor.max-error-message-length` | `1000` | 回传错误摘要最大长度 |
| `peach.scheduler.rocket.require-jdbc` | `false` | 为 `true` 时强制 JDBC Outbox/幂等，禁止内存实现 |
| `peach.scheduler.quartz.group` | `PEACH_SCHEDULER` | Quartz Provider 的 Job/Trigger 分组 |
| `peach.virtual-thread.groups.scheduler.max-concurrency` | `256` | Scheduler Handler 真实执行业务代码的最大并发数 |
| `peach.virtual-thread.groups.scheduler.max-pending` | `512` | Scheduler Handler 等待执行许可的最大 Pending 数 |

执行链路、Provider SPI、SQL 和排障见 [Guide](../../docs/scheduler-guide.md)。

## 边界与限制

- Handler 不得依赖 Quartz API，不得动态执行页面传入的 class/method/SpEL/Shell/SQL。
- 禁止自建游离线程池；Handler 阻塞 IO 执行统一使用 `peach.virtual-thread.groups.scheduler`。
- Quartz 触发、Redisson listener 等平台线程生命周期不由 Scheduler Handler 虚拟线程组替代。
- 日志只记录 `executionId`、`jobCode`、`handlerName` 等稳定字段，禁止输出完整参数 JSON 或凭据。
- `require-jdbc=true` 时若最终装配内存 Outbox/幂等存储，应用启动 fail-fast。
- 超时仅表示控制面等待超时，不宣称回滚外部副作用。

## 构建与验证

### 业务服务任务登记

服务通过 `@PeachJob` 提供稳定的 `jobCode`、`jobName`，在 Nacos 的 `peach.scheduler.executor.jobs[handlerName]` 提供完整默认任务定义，包括周期、时区、误触发与并发策略、超时、重试、参数和初始状态。控制面首次登记时校验定义并创建任务；元数据缺失时只登记 Handler 和刷新心跳，不创建占位草稿。后续心跳不覆盖管理端已维护的周期、参数、启停或删除状态。同一 Handler 仍可关联其他任务。初始状态由集中配置维护。

在 IDEA 中使用正常环境启动 auth、setting 的现有应用入口，Nacos 提供有效默认周期。`peach-scheduler-quickstart` 接入真实控制面和 Broker。

```bash
mvn -f peach-component/peach-scheduler/pom.xml -Dmaven.test.skip=true package -Pdevelopment
node scripts/check-utf8.mjs
git diff --check -- peach-component/peach-scheduler
```
