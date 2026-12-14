# Starter

以 `peach-middleware/peach-rocket` 为模块边界，以 `peach-component/peach-code` 为新建自动配置类的命名样例。

本页为接入与实现参考，正式约束见 [Starter 规则](../rules/starter.yaml)、[Maven 规则](../rules/maven.yaml) 的相关条目；目录图不要求为结构对称创建模块。

## 模块

```
peach-{name}/
├── pom.xml
├── peach-{name}-autoconfigure/
├── peach-{name}-starter/
└── peach-{name}-quickstart/
```

可选实现单独成模块，像 `peach-rocket-jdbc` 那样，不进入默认 starter。

- autoconfigure 放自动配置、配置属性和默认实现。可有可无的第三方依赖标记 `optional`。
- starter 不放 Java 源码，也不放入只给该能力使用的工具类。它依赖 autoconfigure，并重新声明运行时必需的依赖。工具类留在 autoconfigure 或可选实现模块，避免增大 starter 的体积。
- quickstart 放示例应用和对外能力示例，不放 Markdown；内部逻辑与自动配置测试归实现模块。业务服务不依赖 quickstart，测试样例的新增与执行遵循根 AGENTS.md。
- 业务服务只依赖 starter。

## 自动配置

新建类使用 `@AutoConfiguration`，类名 `Peach{Name}AutoConfiguration`。`@AutoConfiguration` 已经通过 `@Configuration` 带上索引，不再声明 `@Indexed`。`PeachRocketAutoConfigure` 保持原名。

类上同时具备：

- `@EnableConfigurationProperties`
- `@ConditionalOnClass`
- `@ConditionalOnProperty(prefix = "peach.{name}", name = "enabled", havingValue = "true", matchIfMissing = true)`
- 可被业务替换的 Bean 使用 `@ConditionalOnMissingBean`

全类名写入 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`。不新增 `spring.factories`。

配置前缀是 `peach.{name}`，`ignoreUnknownFields` 为 false，并提供 `additional-spring-configuration-metadata.json`。

## 登记

在所属聚合 POM 中加入模块。在 `peach-dependencies` 的 `dependencyManagement` 里用 `${revision}` 登记聚合模块、autoconfigure、starter 和可选模块。子模块版本不手写 `1.0.0-SNAPSHOT`。
