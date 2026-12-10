# peach-cloud

[English](README.en-US.md) | 中文

`peach-cloud` 是基于 Java 21、Spring Boot 3.5.x、Spring Cloud 2025.x 构建的企业级微服务工程。仓库同时包含业务服务、网关、公共组件、中间件 Starter、前端、部署脚本与工程文档。

## 项目结构

```text
peach-cloud/
├── peach-auth/               # 认证、用户、角色、资源与权限
├── peach-gateway/            # API 网关
├── peach-fileservice/        # 文件业务服务
├── peach-message/            # 消息、公告、站内信与推送
├── peach-setting/            # 字典、值集、通知与多语言配置
├── peach-monitor/            # 监控与审计业务
├── peach-generator/          # 代码生成业务
├── peach-scheduled/          # 分布式调度控制面
├── peach-common/             # 业务无关公共基础能力
├── peach-component/          # 可复用组件 Starter
├── peach-middleware/         # 中间件 Starter
├── peach-cloud-front/        # Vue 3 + TypeScript + Vite 前端
├── docs/                     # 项目级设计、接入和运维文档
└── deploy*/                  # 本地与 CI/CD 部署编排
```

具体版本以根 `pom.xml`、`peach-dependencies/pom.xml` 和前端 `package.json` 为准。

## Starter 规范

`peach-component` 与 `peach-middleware` 中可复用能力统一采用三层对外结构：

```mermaid
flowchart LR
    App[业务服务] --> Starter[*-starter]
    Starter --> Auto[*-autoconfigure]
    Quick[*-quickstart] --> Starter
    Auto --> Runtime[公共契约 / 配置 / 默认实现 / SPI]
```

- `*-autoconfigure`：公共契约、配置绑定、自动配置、默认实现、SPI/Provider 装配。
- `*-starter`：业务接入的最小依赖入口。
- `*-quickstart`：可运行的最小接入样例，不作为生产依赖。
- `core`、`common`、`provider-*`、`transport-*` 只有存在真实独立职责时保留。
- 非业务 Starter 不再使用 `example` / `*-example`，统一使用 `quickstart`。

auth、fileservice、gateway、generator、message、monitor、setting 的启动入口通过 `@SpringBootApplication(scanBasePackages = "com.peach")` 保留 Boot 默认扫描过滤器，不再额外声明 `@ComponentScan`。自动配置由 `AutoConfiguration.imports` 加载，避免条件 Bean 因提前扫描而缺失。Redis 与 Redisson 按能力引入 Starter，由 Starter 提供必要客户端依赖。配置元数据、运行依赖和扫描边界见 [`AGENTS.md`](AGENTS.md) 第 5 节。

## 模块导航

### 业务服务

| 模块 | 职责 |
| --- | --- |
| `peach-auth` | 登录、用户、机构、角色、菜单、资源和权限 |
| `peach-fileservice` | 文件业务、元数据和存储接入 |
| `peach-message` | 公告、站内信、待办和推送 |
| `peach-setting` | 字典、值集、通知与国际化配置 |
| `peach-monitor` | 运行监控、审计与查询 |
| `peach-generator` | 数据源、元数据、模板与代码生成 |
| `peach-scheduled` | 调度任务定义、状态、执行记录与控制面 |
| `peach-gateway` | 统一入口、认证、权限与网关治理 |

### 通用组件

[`peach-component`](peach-component/README.md) 维护 Captcha、Code、Email、Initialize、Observability、Scheduler、Storage 与 Virtual Thread 等可复用能力。

### 中间件

[`peach-middleware`](peach-middleware/README.md) 维护 RocketMQ、Redis、Redisson、MongoDB、Sa-Token 与 OpenFeign 接入。未形成真实 Starter 实现的占位模块不进入聚合构建。

## 构建

完整 Maven 构建：

```bash
mvn clean package -Pdevelopment
```

只构建指定模块及依赖：

```bash
mvn -pl peach-component/peach-virtual-thread -am test -Pdevelopment
mvn -pl peach-middleware/peach-rocket -am test -Pdevelopment
```

前端独立构建：

```bash
cd peach-cloud-front
npm install
npm run build
```

## 文档约定

- `README.md` 为中文主文档，`README.en-US.md` 为英文等价文档，功能、配置、API、命令、图和限制变更时必须同步。
- 家族 README 负责定位、依赖、配置、调用和边界。复杂自研模块的 guide 与 JSR 手册在 [`docs/`](docs/README.md)。`*-quickstart` 不放 Markdown。
- 技术事实以当前源码、配置、测试、POM、SQL、quickstart 和当前版本官方文档为依据。
- 架构、调用链、状态、生命周期和数据流优先使用 Mermaid / PlantUML / draw.io 表达。

项目 Agent、Rule、Skill 和统一质量门禁约定见 [`AGENTS.md`](AGENTS.md)。

CI 或用户明确要求时运行 `node scripts/verify-changes.mjs`；默认交付只审阅源码，不自动构建或测试。后端规范门禁阻断新增的确定性违规，并保留全仓历史问题与人工复核候选；明确要求严格检查时覆盖指定整改文件。命令、CI 行为和本轮整改边界见 [仓库检查约定](AGENTS.md#7-按需验证与交付)。

## 首次数据库初始化

七个 JDBC 应用通过共享 Flyway V1 完成全新空库的结构与系统数据初始化，包含统一业务编码及管理权限。首次初始化和已有开发库的处理边界见 [Peach Database](peach-database/README.md)。

## 组件接入示例

可运行示例在各家族的 `*-quickstart`，生产模块只依赖对应 starter。Maven `development` / `production` / `docker` 分别选择 `dev` / `prod` / `docker`。`application.yml` 只选择 profile；环境文件声明应用名和 Nacos 导入。连接参数用 `NACOS_SERVER_ADDR`、`NACOS_NAMESPACE_ID`、`NACOS_GROUP`、`NACOS_USERNAME`、`NACOS_PASSWORD` 覆盖。

各环境在同一 namespace、`PEACH-CLOUD` group 发布 Data ID `peach-quickstart.yml`。示例开关位于 `quickstart.<能力>.demo`，只控制是否执行 Runner，不跳过该应用必要 Bean 和真实依赖的初始化。底层能力仍使用原有 `peach.*` / `spring.*` / `rocketmq.*` 前缀。Nacos namespace 不隔离 Redis key、数据库、MQ Topic 或存储 bucket。账号、密码和签名凭据不写入源码。各家族自己的配置和调用见对应 README。
