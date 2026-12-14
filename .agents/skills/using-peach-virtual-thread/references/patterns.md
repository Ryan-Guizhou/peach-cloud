# 虚拟线程接入样例

## 分组注入与结果等待

调用方依赖 peach-virtual-thread-starter。使用 com.peach.virtualthread.annotation.VirtualGroup 和 com.peach.virtualthread.api.VirtualExecutorService，业务类声明 private final VirtualExecutorService executor。构造器片段如下，database 采用 quickstart 的演示组名，接入时换成已配置的业务组。

```java
public BusinessService(@VirtualGroup("database") VirtualExecutorService executor) {
    this.executor = executor;
}
```

以下为基于当前 submit(Callable) 契约的改写方法，使用 java.util.concurrent.Callable/Future/TimeUnit/ExecutionException/TimeoutException。task 是调用方提供的真实阻塞 I/O，timeoutSeconds 为已校验的正数等待预算。本例约定任务归当前请求所有，允许在等待超时或中断时尝试取消。

```java
/**
 * 提交当前请求拥有的阻塞任务并等待结果。
 *
 * @param task 可响应中断的业务任务
 * @param timeoutSeconds 等待预算，单位秒
 * @return 业务任务结果
 * @throws InterruptedException 等待线程被中断
 * @throws ExecutionException 任务执行失败
 * @throws TimeoutException 等待超时
 */
public String execute(Callable<String> task, long timeoutSeconds)
        throws InterruptedException, ExecutionException, TimeoutException {
    Future<String> future = executor.submit(task);
    try {
        return future.get(timeoutSeconds, TimeUnit.SECONDS);
    } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
        future.cancel(true);
        throw ex;
    } catch (TimeoutException ex) {
        future.cancel(true);
        throw ex;
    }
}
```

任务依赖按项目方式注入。提交本身可能抛 RejectedExecutionException，调用方按容量错误处理；ExecutionException 的原因接入现有异常契约，不能回退成空的成功结果。cancel(true) 只是取消请求，不能证明远端 I/O 停止或副作用回滚；I/O 客户端本身也需超时。任务允许脱离请求继续执行时，应另行明确结果归属和观察方式，不能直接照搬本例取消策略。线程切换不自动传播调用线程的 Spring 事务。

共享 VirtualExecutorService 由应用统一关闭，不能在单次请求中使用 try-with-resources 或 shutdown；业务只管理自己提交的任务。

## 超时与生命周期

以导出预览为例，HTTP 请求只需要本次预览结果，等待超时后可以按上面的方式请求取消，并限制存储客户端调用时长。真正的导出任务如果在响应返回后仍要继续，应使用有持久状态的任务入口，把任务标识及状态交给调用方查询。结果由对应任务处理链收口，页面断开连接时按任务契约决定是否取消。

VirtualGroupSubmitExample 的等待超时会请求取消本次 Future，中断恢复线程标志并请求取消；两者都不证明下游已退出。配合 VirtualRejectExample 区分 REJECT 与 BLOCK 的准入预算，继续按真实任务退出释放许可。共享执行器由 Spring 关闭，业务调用方不能在单次请求后 shutdown。环境和业务组配置见 [家族 README](../../../../peach-component/peach-virtual-thread/README.md) 与 [Guide](../../../../docs/virtual-thread-guide.md)。
