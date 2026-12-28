# peach-initialize

[English](README.en-US.md) | 中文

`peach-initialize` 用于组织应用启动期初始化处理器，例如缓存预热、必要资源检查和内存映射初始化。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-initialize-autoconfigure` | `InitializeHandler` 契约、编排和自动配置 |
| `peach-initialize-starter` | 业务接入依赖入口 |
| `peach-initialize-quickstart` | 最小处理器接入验证 |

业务模块依赖：

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-initialize-starter</artifactId>
</dependency>
```

公开入口是业务侧实现的 `InitializeHandler`（或继承对应生命周期抽象类）。自动装配的四个执行器按 `type()` 分组，再按 `executeOrder` 升序调用 `executeInitialize(ConfigurableApplicationContext)`：

- `APP_INITIALIZING_BEAN`：`InitializingBean#afterPropertiesSet`
- `APP_POSTCONSTRUCT`：`@PostConstruct`
- `APP_EVENT_LISTENER`：`ApplicationStartedEvent`
- `APP_COMMAND_LINE_RUNNER`：`ApplicationRunner`

可运行示例在 `peach-initialize-quickstart`，按上面四个阶段注册处理器。`executeOrder` 只排序同一阶段内的 Handler。示例不需要外部存储。

## 启动控制

```yaml
peach:
  initialize:
    enabled: true
    slow-task-threshold: 3s
    tasks:
      "[setting.login-config.warmup]":
        enabled: true
```

同一应用上下文中的 `taskName()` 必须唯一，默认使用 Spring Bean 名。同阶段顺序相同时按任务名排序。两个 Bean 回调分别在对应执行器初始化时触发。后期任务建议声明为 `AbstractAppStartedEventHandler` 或 `AbstractAppCommandLineHandler` 的具体子类，便于早期执行器按类型跳过。以通用接口声明或自定义 `type()` 时仍可能提前实例化。

可选缓存预热继承 `AbstractCacheWarmupHandler`，实现 `executeOrder()` 与 `warmUp()`，通过注入的缓存代理加载数据。结果无效时抛出运行时异常。预热在运行器阶段执行，默认采用 `CONTINUE`。已有处理器默认为 `FAIL_FAST`。必要任务可以在失败后允许启动，同时禁止通过配置关闭。有必要任务或组合组件时关闭总开关会阻止启动。

带点的任务名在 YAML 中用方括号保留原名。开关变更在下次启动生效。慢任务阈值只触发告警。注入 `InitializeTaskExecutor` 后调用 `results()` 可查看当前上下文内存中的状态、耗时和异常类型。每个实例独立执行。

## 边界

- 初始化任务必须有界，不能无限等待或承载不可控大任务。
- 初始化不替代数据库迁移工具。
- 多实例下需要明确重复执行、并发和幂等语义。
- 初始化失败是阻断启动还是降级运行必须由当前处理器契约和配置明确。
