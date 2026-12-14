---
name: using-peach-virtual-thread
description: 提交阻塞 I/O、选择业务执行组、接入异步调用或调整拒绝、超时、取消和关闭时使用。
---

# Peach 虚拟线程

## 接入起点

先确定任务归属、执行组和等待预算。[请求内等待](references/patterns.md#分组注入与结果等待)展示超时、中断与失败如何交给调用方。

在调用方核对 `peach-virtual-thread-starter` 和现有业务组。通过受管 `VirtualExecutorService` 提交任务，调用方处理拒绝、超时和异常，并按契约决定是否取消。

按本次目标读取接口、实现、Permit 或配置的相关路径，不默认加载整组类；不从旧线程池语义反推。

## 按场景选择入口

| 当前目标 | 入口与容易忽略的边界 |
| --- | --- |
| 业务阻塞任务 | 现有业务组的 `VirtualExecutorService`，用 execute/submit/supplyAsync 的所需契约 |
| 多业务组隔离 | `VirtualExecutorRegistry` 与配置；不每次 new Executor |
| *Async 调用 | 显式使用受管 Executor，避免阻塞任务落入默认公共池 |
| 定时触发 / 框架线程 | 先区分调度器与真正干活的任务，不把所有平台线程机械换成 VT |
| 取消、关闭或拒绝 | 追踪任务到 Permit 的真实释放路径，而不是只检查 Future 状态 |

## 核心不变量

- One Task One Virtual Thread；不把虚拟线程重新池化成 worker pool。
- `max-concurrency` 限制真实运行任务，`max-pending` 限制已准入但等待执行的任务。
- `REJECT` 必须显式拒绝；`BLOCK` 必须有 `acquire-timeout` 等有界等待。
- Admission / Execution Permit 只能由拥有它的任务生命周期释放一次，成功、异常、拒绝、取消、中断、关闭都不能泄漏或重复释放。
- `cancel(true)` 可请求中断 runner，但 Execution Permit 只能在 runner 真实退出后释放。
- shutdown 后不接收新任务；优雅关闭与 `shutdownNow` 必须让 Future、任务注册表和 Permit 最终收敛。
- 不跨线程传播 Spring 事务；需要数据一致性时使用明确事务边界、幂等、Outbox/补偿等机制。
- 适合阻塞 IO；CPU 密集任务仍应使用受控平台线程/专用执行资源。

## 修改检查

执行模型变化从源码核对相关分支：success、rejection、block timeout、interruption、cancellation、exception、shutdown、shutdownNow。

公共 API 变化检查直接关联的接口、实现、Future、registry、quickstart 与调用方。配置变化以 `VirtualThreadProperties` 为事实源并同步配置 metadata/tests。


接入样例与排障入口仅按需读取 [usage.md](references/usage.md)。

## 按需资料

[家族 README](../../../peach-component/peach-virtual-thread/README.md) 写入口选择和生产边界，容量与配置见 [Guide](../../../docs/virtual-thread-guide.md)，可运行示例在 `peach-virtual-thread-quickstart`。

## 使用后增量自查

- [ ] 检查本次阻塞任务使用已有受管业务组，*Async 显式绑定 Executor，没有重新池化虚拟线程或落入公共池。
- [ ] 分别核对准入/执行上限、Pending、REJECT / BLOCK 与等待预算；拒绝、下游超时和执行异常分别处理。
- [ ] 沿 success、异常、拒绝、超时、取消、中断和关闭检查本次相关许可所有权；取消标志不被当作任务已真实退出。
- [ ] 检查中断恢复、Future 结果观察和实际任务取消路径；共享执行器不在单个请求中关闭。
- [ ] 事务没有被假定跨线程传播；组配置、关闭责任和相关用例随变动同步，未以演示观察状态宣称外部 I/O 已完成。
