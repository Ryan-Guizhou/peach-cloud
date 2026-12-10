# peach-virtual-thread

Peach Cloud 的 Java 21 Virtual Thread Starter，用于 **阻塞 I/O** 场景下的统一异步执行与资源隔离。它提供静态业务分组、有界并发、Pending 控制、`REJECT / BLOCK` 背压、标准 `ExecutorService` 兼容入口、受管 `CompletableFuture`、运行快照与 Spring 优雅关闭。

[English](./README.en-US.md)

<!-- doc-sync:positioning -->
## 1. 适用场景

适合把数据库、远程 HTTP、对象存储、邮件等阻塞调用放到虚拟线程中执行，同时用业务组级容量保护真实下游资源。

```mermaid
flowchart LR
    Service[Business Service] --> DB[database group]
    Service --> Remote[remote group]
    Service --> Storage[storage group]
    DB --> DBResource[(Database)]
    Remote --> API[Remote API]
    Storage --> OSS[Object Storage]
```

一个任务对应一个虚拟线程，不池化虚拟线程。容量公式、两级 Permit 和背压等待见 [Guide](../../docs/virtual-thread-guide.md)。

<!-- doc-sync:modules -->
## 2. 模块结构

```text
peach-virtual-thread/
├── peach-virtual-thread-autoconfigure/  # 公共契约、并发控制、自动配置与生命周期
├── peach-virtual-thread-starter/        # 业务侧最小依赖聚合
├── peach-virtual-thread-quickstart/     # 可运行接入示例
├── README.md
└── README.en-US.md
```

<!-- doc-sync:quick-start -->
## Quick Start

可运行示例在 `peach-virtual-thread-quickstart`。在 Nacos 配置 `database`（BLOCK）和 `burst`（REJECT）两组后，示例展示分组提交、容量拒绝和受管 Future 取消。业务侧用 `@VirtualGroup` 注入 `VirtualExecutorService`。取消和关闭的约束见第 6 节。

## 4. 如何选择调用入口

| 场景 | 推荐入口 | 说明 |
| --- | --- | --- |
| 从传统线程池迁移 | `submit(...)` | 保持 `ExecutorService` / `Future` 使用习惯 |
| 异步结果编排 | `supplyAsync(...)` / `runAsync(...)` | 返回组件受管 `CompletableFuture` |
| 按业务组名称动态路由 | `VirtualExecutorRegistry` | 仍然经过对应组的并发与背压控制 |
| Fire-and-forget | `execute(...)` | 没有 Future 承接异常，需要明确异常处理语义 |

如果需要组件提供的取消与实际虚拟线程生命周期联动，不要用 JDK `CompletableFuture.supplyAsync(fn, executor)` 替代组件自己的 `supplyAsync`。

<!-- doc-sync:capacity -->
## 5. 容量与背压

每组同时限制正在执行的任务，以及已经准入、尚未执行的任务。`REJECT` 在容量满时立即拒绝，`BLOCK` 只做有界、可中断的准入等待。公式和 Permit 释放见 [Guide](../../docs/virtual-thread-guide.md)。

生产容量按数据库连接池、HTTP 客户端并发和存储吞吐设置。虚拟线程降低的是等待成本，不增加下游容量。

<!-- doc-sync:production-boundaries -->
## 6. 生产边界

- **事务**：线程切换后不会自动继承原 Spring 事务上下文。需要一致性时在异步任务内重新定义事务边界，或采用业务层一致性方案。
- **取消**：`cancel(true)` 只请求中断，不证明业务已经停止。Permit 何时释放见 Guide。
- **关闭**：全部业务组共享一份 `shutdown-await`。关闭步骤见 Guide。业务请求不要调用 `shutdown`。
- **动态配置**：业务组和容量目前是启动期静态配置，不承诺运行期热更新。
- **工作负载**：主要面向阻塞 I/O，不替代 CPU 密集型任务的专用执行策略。

<!-- doc-sync:docs -->
## 7. 深入文档

| 文档 | 内容 |
| --- | --- |
| [Guide](../../docs/virtual-thread-guide.md) | 双容量、Permit、提交/取消、关闭、全量配置和公共 API |

README 写适用场景、入口选择和生产边界。容量公式、Permit、全量配置和关闭步骤在 Guide。
