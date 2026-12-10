# peach-virtual-thread

对外接入见 [家族 README](../peach-component/peach-virtual-thread/README.md)。本文说明当前实现的并发模型、配置和公共入口。

## 1. 容量模型

入口选择、下游容量怎么取值，以及事务、关闭和生产边界见家族 README。这里只写实现约束。单个业务组满足：

```text
Running <= maxConcurrency
Pending <= maxPending
Accepted <= maxConcurrency + maxPending
```

`max-concurrency` 限制真正进入业务逻辑的任务数。`max-pending` 限制已经准入、但尚未拿到执行许可的任务数。

## 2. 模块关系

```mermaid
flowchart LR
    App[Business Service] --> Starter[peach-virtual-thread-starter]
    Starter --> Auto[peach-virtual-thread-autoconfigure]
    Auto --> Registrar[VirtualExecutorBeanDefinitionRegistrar]
    Registrar --> DB[VirtualExecutorService: database]
    Registrar --> Storage[VirtualExecutorService: storage]
    Registrar --> Remote[VirtualExecutorService: remote]
    DB --> DBGuard[GroupConcurrencyController]
    Storage --> StorageGuard[GroupConcurrencyController]
    Remote --> RemoteGuard[GroupConcurrencyController]
    Auto --> Registry[VirtualExecutorRegistry]
```

业务组来自启动期 `peach.virtual-thread.groups`。每个组创建独立的 `VirtualExecutorService`，并注册到 `VirtualExecutorRegistry`。当前实现不在运行期创建、删除或调整业务组容量。

## 3. 双容量与 Permit

`GroupConcurrencyController` 使用两个 `Semaphore`：

- Admission：容量为 `maxConcurrency + maxPending`，在创建受管任务前限制总活动任务数。
- Execution：容量为 `maxConcurrency`，限制真正进入业务逻辑的任务数。

```mermaid
flowchart TD
    Submit[Submit task] --> State{Executor accepts new task?}
    State -->|No| RejectShutdown[Reject]
    State -->|Yes| Admission{Acquire Admission permit}
    Admission -->|REJECT and full| RejectCapacity[Reject immediately]
    Admission -->|BLOCK and full| WaitAdmission[Bounded interruptible wait]
    WaitAdmission -->|Timeout / interrupted| RejectWait[Reject]
    Admission -->|Acquired| Execution{Try Execution permit}
    WaitAdmission -->|Acquired| Execution
    Execution -->|Acquired| Running[RUNNING]
    Execution -->|Unavailable| Pending[PENDING in virtual thread]
    Pending --> WaitExec[Interruptible wait for Execution permit]
    WaitExec --> Running
    Running --> Task[Business task]
    Task --> Finish[Completion / failure / cancellation]
    Finish --> Release[PermitLedger releases owned permits exactly once]
```

`REJECT` 对 Admission 做即时 `tryAcquire()`。`BLOCK` 在提交线程上执行带超时、可中断的 `tryAcquire(timeout)`。Pending 等待发生在已受 `maxPending` 限制的虚拟线程中。

许可获取与释放分开：控制器只负责获取，`PermitLedger` 在任务清理阶段释放。任务只有获得 Admission 后才进入受管生命周期。Execution Permit 只代表真实业务逻辑的并发名额。成功、异常、中断、取消和关闭都由任务清理归还自身持有的 Permit。Future 已完成或调用方已取消时不能提前释放；真实 runner 未退出时仍占用执行容量。

## 4. 提交、取消与背压

`VirtualExecutorService` 继承 `ExecutorService`，并提供受管 `CompletableFuture`。对组件自己创建的 Future，`cancel(true)` 会向实际虚拟线程发出中断请求。取消不等于业务代码已经停止；底层调用不响应中断时，Permit 仍要等 runner 退出后释放。

把本执行器传给 JDK `CompletableFuture.supplyAsync(fn, executor)` 时，返回的是 JDK 自己管理的 Future，取消语义与组件的 `supplyAsync` 不同。需要可控取消时使用组件提供的受管 API。

容量耗尽、等待超时、等待被中断或执行器已关闭时，提交可能以 `RejectedExecutionException` 体系异常失败。调用方不应把拒绝当成成功。

`REJECT` 适合调用方已有降级或失败反馈、且请求线程不应被等待占用的场景。`BLOCK` 允许提交线程在 `acquire-timeout` 内等待 Admission，仍然是有界等待。`BLOCK` 只限制等待准入的时间；任务一旦准入，Pending 阶段等待 Execution Permit 的时长由正在执行的任务释放容量的速度决定。中断时恢复 interrupt flag，并以拒绝异常向上传播。

## 5. 配置

前缀：`peach.virtual-thread`。

| 配置项 | 类型 | 默认值 | 约束 |
| --- | --- | --- | --- |
| `enabled` | `boolean` | `true` | 是否启用自动装配 |
| `thread-name-prefix` | `String` | `peach-vt-` | 非空 |
| `shutdown-await` | `Duration` | `30s` | 不得为负；必须可安全转换为纳秒。全部业务组共享这一等待上限 |
| `groups.<name>.max-concurrency` | `int` | `256` | `> 0` |
| `groups.<name>.max-pending` | `int` | `512` | `>= 0` |
| `groups.<name>.backpressure` | `BackpressurePolicy` | `REJECT` | `REJECT` / `BLOCK` |
| `groups.<name>.acquire-timeout` | `Duration` | `50ms` | `BLOCK` 时必须为正且可转换为纳秒 |

`max-concurrency + max-pending` 不能超过 `Integer.MAX_VALUE`。业务组名称不能为空。

```yaml
peach:
  virtual-thread:
    enabled: true
    thread-name-prefix: peach-vt-
    shutdown-await: 30s
    groups:
      database:
        max-concurrency: 50
        max-pending: 100
        backpressure: BLOCK
        acquire-timeout: 50ms
```

`peach-virtual-thread-quickstart` 使用 `database`（BLOCK）和 `burst`（REJECT，小容量）两组演示。生产按连接池、HTTP 客户端并发和存储吞吐调整。

## 6. 公共入口

| API | 返回值 | 用途 |
| --- | --- | --- |
| `groupName()` | `String` | 当前业务组名称 |
| `submit(Callable<T>)` / `submit(Runnable)` / `submit(Runnable, T)` | `Future` | 标准提交，受组容量和生命周期管理 |
| `supplyAsync(Supplier<T>)` | `CompletableFuture<T>` | 组件受管的异步结果 |
| `runAsync(Runnable)` | `CompletableFuture<Void>` | 组件受管的无返回值任务 |
| `snapshot()` | `VirtualGroupSnapshot` | 当前组只读运行快照 |
| `activeTasks()` | `List<VirtualTaskSnapshot>` | 当前活动任务快照 |

按组注入：

```java
public ReportService(
        @VirtualGroup("database") VirtualExecutorService databaseExecutor) {
    this.databaseExecutor = databaseExecutor;
}
```

`VirtualExecutorRegistry` 保存启动期已创建的执行器。`get(String)` 对未知或空组名抛出 `IllegalArgumentException`。`submit` / `execute` 按组名路由，不绕过容量、背压和 Permit，也不在运行期创建业务组。`groupNames()` 与 `all()` 返回不可变集合。按场景选择哪个入口见家族 README。

## 7. 关闭与边界

`VirtualExecutorRegistry` 实现 `DisposableBean`。容器关闭时先对全部业务组 `shutdown()`，再在共享的 `shutdown-await` 内等待。超出剩余时间或等待被中断时，对尚未终止的执行器 `shutdownNow()`，并在中断路径恢复中断状态。`shutdown-await` 不是每组各得一份完整预算。

关闭后不应继续接收新任务。Pending 和 Running 任务能否尽快退出，取决于业务代码和客户端是否响应中断。业务请求不要调用 `shutdown` / `close`。调用侧不承诺的事项见家族 README。
