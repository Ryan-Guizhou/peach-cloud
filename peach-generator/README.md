# peach-generator

[English](README.en-US.md) | 中文

最后更新时间：2026-12-10  
artifactId：`peach-generator`  
类型：代码生成业务域聚合模块

## 模块定位

`peach-generator` 是代码生成业务域的聚合模块，按 common、entity、service、rest、launch 五层拆分。当前分支只落地了启动装配和健康检查，数据源管理、元数据读取、模板与生成配置、代码预览等业务实现尚未提交到本仓库。

本模块已具备：

- Spring Boot 启动入口，使用仓库统一的 `scanBasePackages = "com.peach"` 扫描约定。
- 独立的 Hikari 数据源、`SqlSessionFactoryBean` 和事务管理器装配，供生成器自身的元数据库使用。
- 健康检查接口 `GET /generator/health`。
- REST 层统一异常处理。

本模块尚不提供：

- 数据源增删改查与连接测试接口。
- 表、列、索引等数据库元数据读取。
- 模板管理、生成配置和代码预览接口。
- 生成结果写盘或写入目标模块。

不要按本模块的存在反推这些能力可用；接入前以当前分支源码和 POM 为准。

## 子模块

| 子模块 | 职责 | 当前内容 |
| --- | --- | --- |
| `peach-generator-common` | 生成器公共对象和常量 | 仅 POM |
| `peach-generator-entity` | 数据源、元数据、模板、生成配置等实体模型 | 仅 POM |
| `peach-generator-service` | 元数据读取、模板处理和生成逻辑 | 仅 POM |
| `peach-generator-rest` | 生成器 REST 接口 | `GlobalExceptionHandler` |
| `peach-generator-launch` | Spring Boot 启动模块 | 启动类、数据源属性、健康检查 |

## 关键入口

| 类型 | 路径 |
| --- | --- |
| 启动类 | `peach-generator-launch/src/main/java/com/peach/generator/launch/PeachGeneratorApplication.java` |
| 数据源属性 | `peach-generator-launch/src/main/java/com/peach/generator/launch/datasource/DataSourceProperties.java` |
| 健康检查 | `peach-generator-launch/src/main/java/com/peach/generator/launch/health/HealthController.java` |
| 异常处理 | `peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java` |
| 启动配置 | `peach-generator-launch/src/main/resources/application-dev.yml` |

## 启动与配置

`peach-generator-launch` 通过 `@EnableDiscoveryClient` 注册到 Nacos，并从 Nacos 导入 `peach-common.yml`、`peach-openfeign.yml`、`peach-satoken.yml`、`peach-datasource.yml`、`peach-store.yml`、`peach-redis.yml`、`peach-knife4j.yml` 和 `peach-generator.yml`。本地 `application-*.yml` 只保留启动引导和 Nacos 连接参数。

数据源绑定前缀是 `spring.datasource.hikari`。账号密码等敏感值只放在 Nacos 或环境变量，不提交到仓库。

## 边界与限制

- 生成器元数据库与被生成代码的目标库应分开授权，连接生产库前确认只读权限、网络隔离和审计策略。
- 生成结果只是初始代码，仍需编译、格式化和人工审查后才能进入业务模块。
- 模板不要写入生产密钥、真实内网地址或不可公开的业务规则。
- 覆盖已有文件前先做 diff 和备份，避免误删手写逻辑。

## 构建与验证

```bash
mvn -f "peach-generator/pom.xml" -DskipTests package -Pdevelopment
mvn -pl peach-generator/peach-generator-launch -am -Dspring-boot.run.profiles=dev spring-boot:run
```

## 排障指南

| 现象 | 检查点 | 处理方式 |
| --- | --- | --- |
| 启动失败，数据源未绑定 | Nacos 是否导入 `peach-datasource.yml`，`spring.datasource.hikari` 是否完整 | 补齐连接参数后重启，确认 Hikari 配置项名称 |
| `/generator/health` 返回 404 | 网关路由、`scanBasePackages` 是否覆盖 `com.peach.generator` | 检查 Nacos 路由配置和启动类扫描范围 |
| 元数据读取为空 | 当前分支未实现元数据接口 | 不要据此排查数据库权限，先确认实现是否已合入 |

## 后续业务模板的接入条件

现有工程没有可运行的生成模板。新增模板时，按[方法校验手册](../docs/jsr-validation-guide.md)在 Service 接口声明参数约束，给实现类添加 `@Validated`，覆盖分页、详情、创建、更新和批量删除。只有业务键稳定且允许拒绝重复提交时才使用[提交防重](../peach-middleware/peach-redission/README.md)。读写互斥须复用同一资源键并覆盖事务提交。生成的查询仍需检查机构与对象权限。
