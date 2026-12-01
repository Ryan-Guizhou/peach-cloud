# 测试场景

规范来自 Spring AI Alibaba 的现有用例，落到 Peach 时沿用本仓库的 AssertJ 和 quickstart 启动测试。不复制对方的 Apache 许可证头，也不把模型密钥测试当成默认必跑项。

## 放在哪里

测试放在被测代码所在模块的 `src/test/java`，包名与主代码一致。quickstart 只保留启动和对外能力示例。纯逻辑、自动配置和持久化语义放在拥有实现的模块。

JUnit 5。断言使用 AssertJ。一个测试方法只验证一种行为，方法名用 `should` 说明期望结果。类注释写明它守住的契约或曾经出现过的回归。

## 纯逻辑

参照 `ToolRetryInterceptorUnitTest`。不启动 Spring，不连接外部服务。用假的下游直接调用被测对象。至少覆盖：

- 成功后停止，不继续执行后续次数。
- 边界值仍然执行，例如只允许一次时不能一次都不调用。
- 失败策略会抛出约定异常，并带上次数或原因。
- 不可重试的异常立即抛出，不进入后续循环。
- 旧入口和新入口的语义保持一致。

断言具体的次数、状态和返回值。不只判断结果非空。

## 自动配置

参照 `A2aServerMultiAgentAutoConfigurationTest`、`GraphObservationAutoConfigurationTest` 和 `NacosA2aPropertiesTest`。使用 `ApplicationContextRunner` 和 `AutoConfigurations`，不拉起整个应用。至少覆盖：

- 缺少必要依赖时容器不失败，且不创建对外 Bean。
- 依赖和默认配置满足时，只创建一个对外 Bean。
- `enabled=false` 时不创建该能力的 Bean。
- 可选类或可选 Bean 不存在时，核心 Bean 仍可创建。
- 配置项能绑定到 `ConfigurationProperties`，包括嵌套属性。
- 业务已经声明同类型 Bean 时，默认实现退出。

## 序列化与状态

参照 `EdgeCaseSerializationTest`。对象会跨进程、缓存或消息保存时，覆盖空值、嵌套对象、取消或失败状态，以及数值类型在还原后不被放宽。大对象只断言能够还原和类型正确，不把耗时当成唯一断言。

## 隔离和连续调用

参照 `ShortTermMemoryTest`。同一上下文的连续调用要保留约定状态。不同租户、机构或线程的数据互不可见。这个场景用于权限范围、缓存和会话，不用于普通的单次查询。

## 外部依赖

参照 `ReactAgentTest`、`StreamAgentTest` 和 `PostgresSaverTest`。需要密钥、Nacos、RocketMQ 或 Docker 的测试加条件注解，缺少环境时跳过，不让默认 `mvn test` 失败。能用 H2 或假对象表达的事务、回滚和并发，不先起容器。容器测试验证 H2 表达不了的引擎行为。

## 业务数据

修改删除语义、租户机构范围或事务边界时，补三条能失败的用例：成功写入后可以按当前范围读到；不存在或已删除读不到；其他租户或机构的主键读不到、也改不了。只新增一张管理表、且该服务没有测试基座时，不额外制造一个只会通过的空启动测试。
