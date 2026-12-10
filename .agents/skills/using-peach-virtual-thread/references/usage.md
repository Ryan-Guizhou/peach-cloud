# 虚拟线程接入与实现导航

## 只接入业务任务

1. 在调用方核对 `peach-virtual-thread-starter` 及已有业务组配置。构造器参数可用 `@VirtualGroup(实际组名)` 注入该组的 `VirtualExecutorService`，组名沿用业务已有隔离约定。
2. 需要任务结果时使用 submit/supplyAsync，并将 Future 的成功、异常和超时接回调用方业务流程。提交成功只表示进入执行流程，业务成功由任务结果决定。
3. 容量拒绝要通过当前业务的错误或重试路径反馈。需要等待时使用业务允许的有界超时，发生中断时恢复中断标志，并按任务所有权决定是否取消。
4. 请求超时后的任务是否继续执行、是否可重试，取决于业务副作用和幂等约定。共享执行器由应用管理生命周期。

示例目录为 `peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/`。分组注入与 submit 看 `VirtualGroupSubmitExample.java`，取消看 `VirtualCancelExample.java`，拒绝看 `VirtualRejectExample.java`。示例中的组名、任务和等待时间按真实业务重新选择。

## 修改封装或排障

实现位于 `peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/`，只沿目标问题追踪：

- API/业务组：`api/VirtualExecutorService.java`、`registry/VirtualExecutorRegistry.java` 与 Properties。
- 拒绝/等待/超时：`executor/DefaultVirtualExecutorService.java` 到 concurrency controller、Permit ledger；区分已准入 Pending 与真实运行。
- 取消/异常：受管 Future、runner 和释放路径，不能把 Future 已取消当作运行线程已退出。
- 关闭：接收任务开关、待执行任务、运行线程、registry 与 Permit 最终收敛。
- 定时/CPU：先确认任务职责，不因搜索到平台线程就改为 VT，不把框架调度器当业务阻塞执行器。

业务接入不要求先阅读整个内部并发模型。改变背压、取消或释放语义的未确认边界按根 AGENTS.md 提问；不因阅读本文启动压测或运行并发用例。
