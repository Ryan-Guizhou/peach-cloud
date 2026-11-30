# peach-rocket 架构

本文描述本地检出中的 `peach-middleware/peach-rocket`：它做什么、代码怎么分层、一条消息怎么发出去和被消费、可靠投递靠哪两条路径。属性默认值、密钥来源、停机和验收清单仍以现有生产文档为准，本文不重复那三份手册。

| 文档 | 回答的问题 |
| --- | --- |
| 本文 | 模块边界、运行时装配、发送/消费/Outbox/事务的控制流 |
| [生产配置](production-configuration.md) | 每个 `peach.rocket.*` 属性的默认值、单位和约束 |
| [生产运维](production-operations.md) | 建表、位点、租约、重放、清理、停机和验收证据 |
| [整改状态](production-remediation-status.md) | 哪些生产缺口已经改完，哪些还在仓库外 |
| [实施计划](production-hardening-plan.md) | 整改顺序 |
| [历史审计](production-readiness-audit-2026-11-13.md) | 2026-11-13 的快照，不代表当前代码 |

快照：`main` @ `f9f3b90e057879117a9cc98a9236cc245cc8aef6`（2026-11-23，Merge pull request #268）。远程 `https://github.com/Ryan-Guizhou/peach-cloud.git`。版本 `1.0.0-SNAPSHOT`。仓库根目录没有 `LICENSE` 文件。

## 1. 模块是什么

`peach-rocket` 是 Peach Cloud 里的 RocketMQ 业务接入层。业务不直接拼 RocketMQ `Message`，而是发一个 Java 对象；框架把它收成统一信封，按注解解析 Topic/Tag/Key，再交给 RocketMQ Spring。消费端反过来：扫描 `MqMessageHandler`，动态建 Push Consumer，解码信封后做幂等认领，再调用业务 Handler。可选的 JDBC 模块把幂等和 Outbox 落到 `MQ_CONSUME_RECORD`、`MQ_OUTBOX_EVENT`。模块自己的 README 写明生产验收尚未通过。

证据：`peach-middleware/peach-rocket/README.md#L1-L5`，`peach-middleware/peach-rocket/pom.xml#L4-L21`。

## 2. 技术栈

| 层 | 技术 | 证据 |
| --- | --- | --- |
| 语言 / 编译 | Java 21，`maven.compiler.release` | `pom.xml#L13-L18` |
| 构建 JDK 门禁 | Enforcer 要求 JDK 21 | `pom.xml#L360-L368` |
| 应用框架 | Spring Boot 3.5.4 | `pom.xml#L30` |
| 版本 | `${revision}` = `1.0.0-SNAPSHOT` | `pom.xml#L14`，`peach-dependencies/pom.xml#L16` |
| MQ 客户端 | `rocketmq-client` / `common` / `remoting` / `tools` 5.3.4 | `peach-dependencies/pom.xml#L42`，`#L221-L238` |
| ACL | `rocketmq-acl` 5.3.2 | `peach-dependencies/pom.xml#L44`，`#L117-L119` |
| Spring 集成 | `rocketmq-spring-boot-starter` 2.3.3 | `peach-dependencies/pom.xml#L56`，`#L216-L218` |
| 业务入口 | `peach-rocket-starter` 聚合 autoconfigure、Spring Starter、`rocketmq-tools` | `peach-rocket-starter/pom.xml#L18-L30` |
| 持久化 | Spring JDBC；MySQL 集成测试用 `mysql-connector-j`，默认测试用 H2 | `peach-rocket-jdbc/pom.xml#L26-L47`，`#L51-L58` |
| 信封编解码 | Jackson（`spring-boot-starter-json`，optional） | `peach-rocket-autoconfigure/pom.xml#L28-L32` |
| 载荷加密 | JDK `AES/GCM/NoPadding`，算法名 `AES_GCM_AAD` | `AesGcmMqPayloadEncryptor.java#L37-L38`，`#L67-L74` |
| 指标 | 模块内只有 `MqMetrics` SPI；Micrometer 实现在 `peach-observability` | `MqMetrics.java#L6-L13`，`PeachRocketMetricsAutoConfiguration.java#L22-L40` |
| 服务镜像 | `eclipse-temurin:21-jre-alpine` 与 `eclipse-temurin:21-jre` | `deploy/docker/Dockerfile.service#L1`，`deploy-pipline/images/service/Dockerfile#L1` |
| Broker 镜像 | `apache/rocketmq:${ROCKETMQ_VERSION:-5.3.1}` | `deploy-pipline/compose/middleware/docker-compose.yml#L121`，`#L139` |

客户端 5.3.4、ACL 5.3.2、Compose 默认镜像 5.3.1 没有对齐。这是构建期依赖和运行期 Broker 的版本差，后续升级必须一起看。仓库内没有 `.java-version`、`.nvmrc`、`.tool-versions`。没有 Checkstyle / Spotless / SpotBugs 插件；风格门禁是 `scripts/check-java-style.mjs`，由 `scripts/verify-changes.mjs` 调用。

EOL：清单里的 Java 21 与 Spring Boot 3.5.4 没有在仓库内被标成停维。RocketMQ 5.3 是否仍是上游当前维护线，本地检出不能证明，标 `[UNVERIFIED]`。

## 3. 入口

| 入口 | 作用 | 证据 |
| --- | --- | --- |
| `PeachRocketAutoConfigure` | 路由、编解码、幂等、动态 Consumer、事务 Producer、`MqPublisher` | `AutoConfiguration.imports` 第 1 行；类条件在 `PeachRocketAutoConfigure.java#L57-L61` |
| `PeachRocketOutboxAutoConfigure` | `peach.rocket.outbox.enabled=true` 时装配 Store、Publisher、Dispatcher、Replay | `PeachRocketOutboxAutoConfigure.java#L36-L42` |
| `PeachRocketJdbcAutoConfiguration` | `peach.rocket.jdbc.enabled=true` 且存在 `JdbcTemplate` 时，用 JDBC Store 替换内存实现 | `PeachRocketJdbcAutoConfiguration.java#L28-L33` |
| `PeachRocketQuickstartApplication` | 样例进程。默认连配置里的 NameServer；`in-process` profile 走离线发布器 | `PeachRocketQuickstartApplication.java#L7-L19` |
| 业务依赖 | 只引 `peach-rocket-starter`。JDBC 要另引 `peach-rocket-jdbc` | `README.md#L16-L21` |

`PeachRocketAutoConfigure` 类上没有 `@AutoConfiguration`，注册靠 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`。总开关 `peach.rocket.enabled` 默认 true（`matchIfMissing = true`）。`RocketMQTemplate` 不在 classpath 上时整段不装配。

JDBC 配置标了 `@AutoConfigureBefore` 核心和 Outbox 配置，这样 `@ConditionalOnMissingBean` 的内存 Store 会看到已经存在的 JDBC Bean，而不会再注册一份。见 `PeachRocketJdbcAutoConfiguration.java#L30` 与 `PeachRocketAutoConfigure.java#L164-L167`。

## 4. 命令与验证

| 命令 | 用途 | 证据 |
| --- | --- | --- |
| `mvn clean package -Pdevelopment` | 整仓打包。`development` profile 默认激活 | `README.md#L80-L81`，`pom.xml#L84-L91` |
| `mvn -pl peach-middleware/peach-rocket -am test -Pdevelopment` | 本模块及依赖的测试 | `README.md#L87` |
| `mvn -B -ntp -pl peach-middleware/peach-rocket/peach-rocket-jdbc,peach-middleware/peach-rocket/peach-rocket-quickstart -am test -DfailIfNoTests=false` | JDBC 与 quickstart 测试 | `peach-middleware/peach-rocket/README.md#L54` |
| `mvn -pl peach-middleware/peach-rocket/peach-rocket-jdbc -Pmysql-integration -am test` | 打开 MySQL 集成测试。profile 设置 `peach.mysql.integration=true` | `peach-rocket-jdbc/pom.xml#L51-L68` |
| `mvn -pl <module> -Dtest=<TestClass> test` | 跑一个测试类。Surefire 3.5.3 没有改 includes/excludes | `pom.xml#L292-L297` |
| 环境变量 `PEACH_ROCKET_BROKER_TEST=true` 后再跑 `RocketBrokerEndToEndTest` | 真实 Broker 闭环。不设则整类跳过 | `RocketBrokerEndToEndTest.java#L18-L25` |
| `node scripts/verify-changes.mjs` | UTF-8、Agent 治理、Java 风格、Starter 布局、配置元数据、README 双语、文档链接、SQL 聚合、`git diff --check` | `scripts/verify-changes.mjs#L4-L16` |
| `node scripts/check-docs.mjs` | 变更过的 Markdown 代码围栏和相对链接 | `scripts/check-docs.mjs#L14-L27` |

仓库里没有单独的 format 或 typecheck 命令。类型检查就是 `maven-compiler-plugin` 的 `--release 21`。

CI：`.github/workflows/repository-governance.yml` 在 `pull_request` 和推送到 `main` 时运行（`#L3-L7`）。Java 作业使用 Temurin 21（`#L53-L54`），并执行 `mvn -B -ntp -Dapi.version=1.44 verify`（`#L75`）。这些 workflow 是否被设成 required status check、能不能挡住合并，本地检出看不出来，标 `[UNVERIFIED]`。

`RocketBrokerEndToEndTest` 的类注释写明：普通 CI 通过不等于真实 Broker 闭环通过。

## 5. 目录

| 路径 | 作用 |
| --- | --- |
| `peach-rocket-autoconfigure` | 公共 API、默认实现、自动配置。RocketMQ 依赖都是 optional，避免没引 Starter 时硬带客户端 |
| `.../annotation` | `@MqEvent`、`@MqConsumer`、`@MqTransaction`、`@MqEncrypted` |
| `.../core` | `MqPublisher`、信封、发送选项、消费上下文、Handler 接口 |
| `.../route` | 注解路由。Key 表达式只允许只读属性路径 |
| `.../codec` | Jackson 信封；安全开启时换 `SecureJacksonMqMessageCodec` |
| `.../producer` | `RocketMqPublisher`、发送配额、报文预算 |
| `.../consumer` | 动态 Push Consumer、调用器、租约续期 |
| `.../idempotent` | 幂等 SPI 与内存 Store |
| `.../outbox` | Outbox SPI、内存 Store、定时投递 |
| `.../transaction` | 半消息 Producer 与本地事务回查 |
| `.../security` | AES-GCM-AAD、按 keyId 取密钥、加密策略 |
| `.../support` | Topic/Group 命名、ACL/TLS 客户端设置 |
| `.../topic` | `auto-create=true` 时用 Admin 建 Topic |
| `.../error` | 失败分类。默认 `RETRY`；`SKIP` 必须先落可靠失败记录 |
| `.../metrics` | 低基数指标 SPI，默认为 NOOP |
| `peach-rocket-jdbc` | JDBC Outbox 与幂等，默认不启用 |
| `peach-rocket-starter` | 业务要依赖的聚合包 |
| `peach-rocket-quickstart` | 可执行样例，含 in-process 配置 |
| `docs/` | 本文、生产配置、运维、整改与审计 |
| `sql/MQ_CONSUME_RECORD.sql`、`sql/MQ_OUTBOX_EVENT.sql` | 两张表的建表源。总表由单表脚本聚合 |

主源码 88 个 Java 文件，测试 33 个（不含 `target/`）。quickstart 占其中 11 个主源码文件。

## 6. 运行时表面

| 表面 | 钉住的版本 | 证据 |
| --- | --- | --- |
| 编译 | Java 21 | `pom.xml#L13` |
| CI 测试 JDK | Temurin 21 | `.github/workflows/repository-governance.yml#L53-L54` |
| 业务服务镜像 | Temurin 21 JRE | `deploy/docker/Dockerfile.service#L1` |
| 流水线服务镜像 | Temurin 21 JRE（非 alpine） | `deploy-pipline/images/service/Dockerfile#L1` |
| NameServer / Broker / Dashboard | `apache/rocketmq` 默认 5.3.1，可被 `ROCKETMQ_VERSION` 覆盖 | `docker-compose.yml#L112`，`#L121`，`#L139` |
| 客户端库 | 5.3.4 | `peach-dependencies/pom.xml#L42` |
| ACL 库 | 5.3.2 | `peach-dependencies/pom.xml#L44` |
| 幂等 / Outbox 表 | MySQL `DATETIME(3)` 方言的 DDL | `sql/MQ_CONSUME_RECORD.sql#L3`，`sql/MQ_OUTBOX_EVENT.sql#L3` |

构建 JDK、CI JDK 和服务 JRE 都是 21。Broker 镜像默认比客户端库低两个小版本，ACL 又比客户端低一个小版本。peach-rocket 自己没有 Dockerfile；它被打进使用上述 JRE 镜像的业务服务。

## 7. 数据、接口、后台任务、测试

持久化只有两张表，而且 JDBC 模块默认关闭（`PeachRocketProperties.Jdbc.enabled = false`，`PeachRocketProperties.java#L357`）。

- `MQ_CONSUME_RECORD`：唯一键 `(IDEMPOTENT_KEY, CONSUMER_GROUP)`。状态 `PROCESSING` / `SUCCESS` / `FAILED`。`OWNER_TOKEN` + `LEASE_UNTIL` 做认领隔离。见 `sql/MQ_CONSUME_RECORD.sql#L12-L21`。
- `MQ_OUTBOX_EVENT`：`MESSAGE_ID` 唯一。状态与 `MqOutboxStatus` 一致：`INIT`、`SENDING`、`SENT`、`RETRY`、`FAILED`。载荷是 Base64 信封。见 `sql/MQ_OUTBOX_EVENT.sql#L10-L28` 与 `MqOutboxStatus.java#L16-L36`。

表注释仍写着调度传输组件。`sql/README.md#L69` 说明 peach-rocket 尚未投产，直接用这两份当前 DDL，不保留历史迁移脚本。列 `BUSINESS_KEY` 的注释写“通常为 executionId”，那是调度侧用法；peach-rocket 写入的是路由上的业务 Key（`JdbcMqOutboxStore.java#L116`）。

没有 HTTP 管理接口。重放是 `MqOutboxReplayService`，README 写明没有 HTTP 入口（`README.md#L46`）。

后台任务：

- Outbox：`@Scheduled(fixedDelayString = "${peach.rocket.outbox.scan-interval-ms:2000}")`，每轮最多 `batchSize` 次，每次只认领 1 条（`MqOutboxDispatcher.java#L82-L85`）。
- 消费租约：`MqLeaseRenewer` 在 Handler 执行期间续租（`PeachRocketAutoConfigure.java#L109-L112`，`MqConsumerInvoker.java#L222-L229`）。
- Topic 自动创建默认关。打开后才注册 `RocketMqTopicAdmin`（`PeachRocketAutoConfigure.java#L236-L238`）。

测试分成三档：默认可跑的单测与 H2；`-Pmysql-integration` 且系统属性 `peach.mysql.integration=true` 的 `JdbcMySqlIntegrationTest`；环境变量打开才跑的 Broker 端到端测试。

## 8. 上下文与生态

| 项 | 值 |
| --- | --- |
| 远程 | `https://github.com/Ryan-Guizhou/peach-cloud.git` |
| 分支 | `main` |
| HEAD | `f9f3b90e057879117a9cc98a9236cc245cc8aef6` |
| 版本 | `1.0.0-SNAPSHOT` |
| 许可证文件 | 检出中无 |

仓库级约束在 `AGENTS.md`：改 RocketMQ、事件、消费、事务消息、Outbox 时要走 `using-peach-rocket`（`AGENTS.md#L105`）。文档双语成对修改，由 `scripts/check-readme-sync.mjs` 检查。Markdown 相对链接由 `scripts/check-docs.mjs` 检查。

从磁盘能看到的相邻模块：

- `peach-scheduled-service` 依赖 `peach-rocket-starter`（`peach-scheduled/peach-scheduled-service/pom.xml#L50`）。
- `peach-observability-autoconfigure` 依赖 `peach-rocket-autoconfigure`，在 `MeterRegistry` 存在时注册 `MicrometerMqMetrics`，并且 `@AutoConfigureBefore` 核心自动配置（`PeachRocketMetricsAutoConfiguration.java#L24-L40`）。
- 部署 Compose 拉起 NameServer、Broker、Dashboard，并用 `reconcile-rocketmq-topics.sh` 对账 Topic（`.github/workflows/deploy-pipeline.yml#L144-L145`）。该流水线服务的是调度等已接入方，不表示 peach-rocket 自身已验收。

开发时容易踩的点：

- 内存 Store 只适合开发。`production=true` 或显式要求持久化时，Store 必须同时 `isDurable()`、`supportsOwnerFencing()`、`supportsLeaseRenewal()`，否则启动失败（`PeachRocketAutoConfigure.java#L95-L98`，`PeachRocketOutboxAutoConfigure.java#L60-L63`）。
- 注解 `@MqEvent.key` 若以 `#` 开头，只接受只读属性路径；`MqSendOptions.key` 是字面量，不走表达式（`AnnotationMqRouteResolver.java#L54-L55`，`#L84-L92`）。
- 异步和单向发送拒绝 `shardingKey` 与 delay（`RocketMqPublisher.java#L226-L229`）。事务发送同样拒绝这两项（`RocketMqTransactionMessageProducer.java#L167-L168`）。
- 生产模式拒绝广播消费、关闭幂等、以及带 shardingKey 的 Outbox（`DynamicRocketMqConsumerRegistrar.java#L110-L116`，`DefaultMqOutboxPublisher.java#L69-L70`）。
- Broker 端到端和 MySQL 集成默认跳过。quickstart 的 `RocketDemoRunner` 当前只演示普通发布，发布日志不等于消费完成（`README.md#L51-L58`）。

## 9. 架构蓝图

四层依赖方向固定，由 Maven 模块依赖表达，没有额外的 ArchUnit 规则 `[INFERRED]`：

```text
quickstart → starter → autoconfigure
jdbc      → autoconfigure
observability-autoconfigure → autoconfigure（只依赖指标 SPI）
```

autoconfigure 不依赖 jdbc。业务要持久化时显式加 jdbc 依赖并打开 `peach.rocket.jdbc.enabled`。Store、编解码、路由、错误处理、密钥、指标都是 `@ConditionalOnMissingBean`，业务可以替换 Bean。

```mermaid
flowchart LR
    biz[业务服务]
    rocket[peach-rocket]
    rmq[RocketMQ NameServer / Broker]
    db[(MySQL MQ_* 表)]
    obs[peach-observability]

    biz -->|MqPublisher / MqOutboxPublisher| rocket
    rocket -->|RocketMQTemplate / PushConsumer| rmq
    rocket -->|jdbc.enabled 时| db
    obs -->|MqMetrics Bean| rocket
```

```mermaid
flowchart TB
    subgraph app [业务进程]
        pub[MqPublisher / MqOutboxPublisher]
        auto[PeachRocketAutoConfigure]
        jdbc[PeachRocketJdbcAutoConfiguration]
        outbox[PeachRocketOutboxAutoConfigure]
        handlers[MqMessageHandler beans]
    end
    subgraph broker [RocketMQ]
        ns[NameServer]
        bk[Broker]
    end
    auto --> pub
    jdbc --> auto
    jdbc --> outbox
    outbox --> pub
    handlers --> auto
    pub --> ns
    auto --> bk
    outbox --> bk
```

一条普通同步消息的生命周期：

```mermaid
sequenceDiagram
    participant App as 业务
    participant Pub as RocketMqPublisher
    participant Route as AnnotationMqRouteResolver
    participant Codec as MqMessageCodec
    participant SDK as RocketMQTemplate
    participant C as DynamicConsumer
    participant Inv as MqConsumerInvoker
    participant Store as MqIdempotentStore
    participant H as MqMessageHandler

    App->>Pub: publish(payload)
    Pub->>Route: resolve topic/tag/key
    Pub->>Codec: encode envelope
    Pub->>SDK: syncSend
    SDK-->>C: Push
    C->>Inv: invoke(body, broker topic/tag/key)
    Inv->>Codec: decode
    Inv->>Store: claim(event messageId)
    Store-->>Inv: ACQUIRED
    Inv->>H: handle(payload, context)
    Inv->>Store: markSuccess(owner token)
```

### 横切

| 关注点 | 位置 | 证据 |
| --- | --- | --- |
| 配置 | `peach.rocket`，`ignoreUnknownFields = false` | `PeachRocketProperties.java#L30` |
| 客户端身份 | `MqClientSecurity` 把 accessKey/secretKey/TLS 写到 `RocketMQProperties`，再建 ACL Hook | `MqClientSecurity.java#L22-L49` |
| 命名空间 | `%` 前缀被当成原生 Broker namespace。生产模式拒绝把 `%` 写进业务 Topic/Group。Peach 的 `namespace` 只是环境前缀，例如 `dev-biz-order` | `RocketMqNaming.java#L30-L41`，`MqClientSecurity.java#L52-L57` |
| 日志 | 发送和消费日志把业务 Key 打成 `key=redacted` | `RocketMqPublisher.java#L131-L134`，`MqConsumerInvoker.java#L237-L239` |
| 指标 | `publish` / `consume` / `outbox` / `backpressure`。标签必须是内部低基数枚举，禁止消息 ID、业务键、Topic | `MqMetrics.java#L5-L7` |
| 追踪 | `MqTraceContextPropagator`，缺省 `NOOP` | `PeachRocketAutoConfigure.java#L156-L160`，`MqConsumerInvoker.java#L181-L182` |
| 密钥 | `ConfigMqKeyProvider` 只按 keyId 取 16/24/32 字节 AES 密钥，不回退到无名密钥 | `ConfigMqKeyProvider.java` 类注释与 `PeachRocketAutoConfigure.java#L117-L119` |
| 错误 | 默认分类永远 `RETRY`。`SKIP` 只有在失败记录成功落库后才返回，否则继续抛出 | `DefaultMqExceptionClassifier.java#L16-L17`，`MqConsumerInvoker.java#L271-L285` |
| 特性开关 | `enabled`、`production`、`security.enabled`、`outbox.enabled`、`jdbc.enabled`、`transaction.enabled`、`topic.auto-create` | `PeachRocketProperties.java#L36-L67` |

### 从代码里能读出的决定

1. **信封是线协议。** 所有发出去的业务对象先变成 `MqMessageEnvelope`：稳定 `messageId`、路由、生产者应用、载荷类型、版本、头、加密元数据。消费端按同一个模型解码。见 `MqMessageEnvelope.java#L8-L42`。
2. **去重 ID 是信封 ID，不是 Broker 消息 ID。** 默认幂等键是 `event:` + `envelope.messageId()`。见 `DefaultMqIdempotentKeyResolver.java#L28-L32` 与 `MqConsumerInvoker.java#L170-L173`。
3. **至少一次，不是恰好一次。** 发送与数据库 ACK 不在同一个原子操作里。Handler 已成功但 `markSuccess` 失败时不得释放认领，避免再执行一次。见 `MqConsumerInvoker.java#L245-L248`，Outbox 侧见 `MqOutboxDispatcher.java#L192-L197`。
4. **生产可靠消费要求带 fencing 的租约，而不是“先查再写”。** JDBC 用 `OWNER_TOKEN` 更新，更新行数不是 1 就视为过期认领。见 `JdbcMqIdempotentStore.java#L41-L70`。
5. **Outbox 与事务消息是两条路。** Outbox 把已编码信封和业务事务一起提交，再由调度器投递。事务消息是 RocketMQ 半消息，本地事务由 `MqTransactionHandler` 执行和回查。二者都默认存在，但 Outbox 默认关闭，事务 Producer 默认开启。
6. **生产严格模式是失败关闭，不是验收通过。** README 与 Broker 测试注释都这么写。`production=true` 只阻止退回内存 Store、明文降级路径和广播等已知不安全组合。

### 治理

- CI 会跑 `mvn verify` 和 `node scripts/verify-changes.mjs` 里的文档/风格门禁。是否为必需检查：`[UNVERIFIED]`。
- SQL 只改单表脚本，再生成 `ALL_TABLE_CREATE.sql`（`sql/README.md#L72-L77`）。
- README 中英文必须一起改（`scripts/check-readme-sync.mjs#L47-L49`）。
- 本次检出没有 `CODEOWNERS` 文件。评审责任没有写进仓库。

### 加一个事件

1. 定义载荷类型，标 `@MqEvent(topic, tag, key)`。`topic` 写业务名，不要自己拼 `namespace` 前缀，除非关闭 `naming.auto-prefix-env`。
2. 注入 `MqPublisher`，调用 `publish`。需要同事务落库再投递时改用 `MqOutboxPublisher.publish`，并打开 Outbox 与 JDBC。
3. 实现 `MqMessageHandler<载荷>`，标 `@MqConsumer`。同一进程里每个 Handler 的 consumer group 必须不同（`DynamicRocketMqConsumerRegistrar.java#L106-L109`）。
4. 生产环境同时打开 `production`、`jdbc.enabled`，提供持久 Store、ACL/TLS 和 `AES_GCM_AAD`。Topic 预先建好，保持 `topic.auto-create=false`。
5. 本地事务消息另写 `MqTransactionHandler`，用 `publishTransaction`。不要和 delay、shardingKey 组合。

常见失败：

- 把 `MqSendOptions.key` 写成 `#orderId`。运行时 key 是字面量，表达式只在注解上解析。
- 生产打开后仍用内存 Store，或只加了 jdbc 依赖却没设 `peach.rocket.jdbc.enabled=true`。
- 异步发送顺手带上顺序或延迟参数，调用会直接拒绝。
- 用 Broker `msgId` 做业务去重。重投时 Broker ID 会变，信封 `messageId` 不会。
- 消费成功只依赖框架幂等，业务表没有唯一约束。框架保证的是“这个信封 ID 在这个 consumer group 里只进一次 Handler”，副作用本身仍要自己幂等（`README.md#L43`）。
- 在生产 Topic 里写 `%`，想表达环境。那会被当成原生 namespace 并拒绝。

## 10. 子系统：同步发送

`RocketMqPublisher.publish` 走 `publishSync`（`RocketMqPublisher.java#L107-L136`）：

1. `prepareOptions` 补默认超时，拒绝超过 60000ms。
2. `MqRouteResolver.resolve` 得到最终 Topic、Tag、Key。默认实现读 `@MqEvent`，再按 `RocketMqNaming` 加前缀。
3. 顺序和延迟互斥。有 `shardingKey` 又有 delay level 时抛 `MqException`。
4. 先拿发送配额 `admission.acquire("sync")`，再在更小的编码配额里 `buildMessage`。编码发生在 Broker I/O 之前，配额在发送结束或抛错时释放。
5. `buildMessage` 生成 UUID 信封，Jackson（或安全编解码器）编码，`MqProducerMessageGuard.validate` 检查载荷、Header 和 Key 预算，最后把业务 Key 写到 `MessageConst.PROPERTY_KEYS`，并明确放在自定义 Header 之后，避免被覆盖（`#L252-L276`）。
6. 有 shardingKey 则 `syncSendOrderly`，有 delay level 则 `syncSend(..., delayLevel)`，否则 `syncSend`。
7. 只有 `SendStatus.SEND_OK` 算成功（`#L292-L298`）。`publishOneWay` 没有 Broker ACK。

安全编解码在 `security.enabled=true` 时替换普通 Jackson 编解码器（`PeachRocketAutoConfigure.java#L137-L146`）。加密实现把算法限制为 `AES_GCM_AAD`，并用信封字段做 AAD（`AesGcmMqPayloadEncryptor.java#L66-L74`）。

```mermaid
flowchart TD
    A[publish] --> B[prepareOptions]
    B --> C[resolve route]
    C --> D{shardingKey 与 delay 同时存在?}
    D -->|是| X[拒绝]
    D -->|否| E[发送配额]
    E --> F[信封编码与预算校验]
    F --> G{发送模式}
    G -->|shardingKey| H[syncSendOrderly]
    G -->|delay| I[syncSend delayLevel]
    G -->|默认| J[syncSend]
```

## 11. 子系统：动态消费与幂等租约

启动时 `DynamicRocketMqConsumerRegistrar.start` 扫描容器里全部 `MqMessageHandler`（`#L85-L140`）：

- 数量不得超过 `max-dynamic-consumers`。
- 规范化后的 consumer group 在本进程内不可重复。
- 生产或要求持久幂等时禁止广播。
- 生产禁止 `idempotent = false`。
- 任一 Consumer 启动失败会关闭已启动实例，不把半套 Consumer 留在运行状态。

每个 Handler 建一个 `DefaultMQPushConsumer`。构造时传入 `MqClientSecurity.rpcHook`，再 `configureClient` 设置 TLS 与原生 namespace（`#L262-L278`）。位点默认 `CONSUME_FROM_LAST_OFFSET`，只有配置写成 `FIRST_OFFSET` 才从头消费。顺序模式注册 `MessageListenerOrderly`，否则注册并发监听。

`MqConsumerInvoker.invokeInternal`（`#L146-L287`）的顺序是固定的：

1. 按 Handler 泛型解码信封。
2. 若调用方传入了 Broker 的 topic/tag/key，必须与信封一致，否则拒绝。生产还要求信封路由等于该 Consumer 的订阅。
3. 消费上下文的 messageId 用信封 ID。
4. 幂等开启时 `claim`。`SUCCEEDED` 直接返回；不是 `ACQUIRED` 则抛“正在处理”，让 RocketMQ 稍后重试。
5. 生产且启用幂等时必须有 `MqLeaseRenewer`。Handler 执行期间持有租约，返回前 `lease.checkValid()`。
6. `markSuccess` 发生在 Handler 返回之后。若 Handler 已完成而 ACK 失败，认领不释放，异常继续抛出。
7. Handler 未完成时 `markFailed`，再分类。`SKIP` 且 `MqFailureRecorder.record` 成功才吞掉异常；否则 fail-closed，重新抛出。

JDBC 认领（`JdbcMqIdempotentStore.java#L47-L70`）：先 INSERT `PROCESSING` 和 owner token。唯一键冲突后再尝试接手 `FAILED`、已过期的 `PROCESSING`，或已过保留期的 `SUCCESS`。接手条件带旧状态，避免覆盖另一个活着的 owner。

```mermaid
stateDiagram-v2
    [*] --> ACQUIRED: claim 插入或接手过期行
    ACQUIRED --> SUCCEEDED: Handler 成功且 markSuccess
    ACQUIRED --> FAILED: Handler 失败且 markFailed
    SUCCEEDED --> [*]: 未过期的重复投递直接返回
    FAILED --> ACQUIRED: 租约外重试再次 claim
    ACQUIRED --> IN_PROGRESS: 另一所有者仍持有租约
```

停机先关准入、等待 in-flight，再按相反顺序 `shutdown`（`DynamicRocketMqConsumerRegistrar.java#L156-L178`）。排空超时只打警告，不证明回调已经结束。

## 12. 子系统：Outbox 与事务消息

### Outbox

`DefaultMqOutboxPublisher.publishEvent` 不调用 Broker。它解析路由、编码信封、做与直发相同的预算校验，然后 `save` 或 `saveStandalone`（`DefaultMqOutboxPublisher.java#L63-L105`）。返回值是信封 `messageId`，不是 Broker ID。

JDBC `save` 要求当前线程有事务，且事务资源就是这个 `JdbcTemplate` 的 DataSource（`JdbcMqOutboxStore.java#L72-L74`，`#L246-L254`）。`saveStandalone` 允许没有业务事务，但若已经处在别的 DataSource 的事务里，仍会拒绝。生产模式或 `require-transaction` 时，非 standalone 保存必须看到本库事务。

投递在 `MqOutboxDispatcher.dispatch`（`#L82-L220`）：

1. 每轮最多 `batchSize` 次，每次 `claimPending(1)`。
2. 默认在调度线程里 `deliver`。并行模式把单条提交到受管 `ExecutorService`，但仍然 `task.get()` 等完，避免消息在第一次发送前把租约耗尽。顺序或延迟消息强制串行。
3. 发送前 `renew`。续租失败就放弃这条，不再发送。
4. 超时必须大于 0，且小于 Outbox 租约。
5. 只有 `SEND_OK` 才 `markSent`。Broker 已确认但数据库 ACK 失败时，不把行打成发送失败，只记 `ack_failed`，等租约回收后重试。因此消费端必须容忍重复。
6. Broker 没确认时才 `markFailed`。JDBC 失败更新把重试次数加一，达到 20 次进入 `FAILED`（`JdbcMqOutboxStore.java#L296` 附近的 SQL）。

```mermaid
stateDiagram-v2
    [*] --> INIT: 与业务事务一起提交
    INIT --> SENDING: claimPending
    RETRY --> SENDING: 到达 NEXT_RETRY_TIME
    SENDING --> SENT: SEND_OK 且 markSent
    SENDING --> RETRY: Broker 未确认
    SENDING --> FAILED: 重试达到上限
    SENDING --> SENDING: Broker 已确认但 DB ACK 失败，租约到期后重新认领
```

### 事务消息

`publishTransaction` 要求 `RocketMqTransactionMessageProducer` 已启动，且存在与最终 Topic/Tag 匹配的 `MqTransactionHandler`（精确 tag 或 `*`）（`RocketMqTransactionMessageProducer.java#L154-L188`）。单条消息不能覆盖超时，超时只认 `producer.default-timeout`。

半消息发送成功后，SDK 回调 `executeLocalTransaction`。业务返回 `COMMIT` / `ROLLBACK` / 其他；其他以及任何运行时异常都映射成 `UNKNOW`，交给 Broker 回查，而不是在不确定时提交或回滚（`#L442-L457`）。回查 `checkLocalTransaction` 用消息属性 `PEACH_ROCKET_TRANSACTION_KEY` 找回处理器，再解码信封（`#L468-L478`）。找不到处理器同样返回 `UNKNOW`。

事务消息不写 Outbox 表。需要“数据库事务提交了就一定能发出去”时用 Outbox；需要“本地事务成败决定半消息提交或回滚”时用事务消息。两条路径不要叠在同一次发送上。

## 13. 置信度

| 范围 | 等级 | 原因 |
| --- | --- | --- |
| 模块划分、自动配置条件、默认开关 | 高 | 直接读 POM、imports 和配置类 |
| 同步发送、消费调用、Outbox 投递、事务回查的控制流 | 高 | 读了对应方法 |
| 两张表的键和状态 | 高 | 读了 DDL 与 JDBC SQL |
| 命令与本地门禁 | 高 | 读了 README、POM、workflow、`verify-changes.mjs` |
| 客户端 / ACL / Broker 镜像版本差 | 高 | 三处字面量都在检出里 |
| 这些版本是否已 EOL | 未核实 | 仓库没有上游生命周期声明 |
| CI 是否为必需检查 | 未核实 | 分支保护不在本地文件里 |
| 没有 ArchUnit | 推断 | 根 POM 与本模块 POM 没有该插件 |
| 没有 CODEOWNERS | 高 | 检出中不存在该文件 |
| 生产验收是否通过 | 高（结论为否） | README、Broker 测试注释、`sql/README.md#L69` 都写明尚未投产或尚未验收 |
| quickstart 演示是否覆盖消费 | 高（当前只做普通发布） | `README.md#L51` |

## 14. 主要出处

| 文件 | 它确立的事实 |
| --- | --- |
| `peach-middleware/peach-rocket/README.md` | 模块职责、接入方式、生产边界、验证命令 |
| `peach-middleware/peach-rocket/pom.xml` | 四个子模块 |
| `peach-dependencies/pom.xml` | RocketMQ 与 Spring 集成版本 |
| `pom.xml` | Java 21、Spring Boot 3.5.4、Surefire、Enforcer |
| `PeachRocketAutoConfigure.java` | 核心 Bean、生产 Store 校验、事务与 Publisher 装配 |
| `PeachRocketOutboxAutoConfigure.java` | Outbox 默认内存实现与持久化校验 |
| `PeachRocketJdbcAutoConfiguration.java` | JDBC 默认关闭，且排在内存 Store 之前 |
| `RocketMqPublisher.java` | 同步/异步/单向/顺序/延迟发送与信封构造 |
| `MqConsumerInvoker.java` | 解码、路由核对、认领、续租、失败关闭 |
| `DynamicRocketMqConsumerRegistrar.java` | 动态 Consumer 生命周期与生产限制 |
| `DefaultMqOutboxPublisher.java` / `MqOutboxDispatcher.java` | 先落库、后投递、ACK 不确定时不标失败 |
| `JdbcMqOutboxStore.java` / `JdbcMqIdempotentStore.java` | 同库事务、owner token、租约 |
| `RocketMqTransactionMessageProducer.java` | 半消息与 UNKNOW 回查 |
| `RocketMqNaming.java` / `MqClientSecurity.java` | 环境前缀与原生 namespace、ACL/TLS |
| `sql/MQ_CONSUME_RECORD.sql` / `sql/MQ_OUTBOX_EVENT.sql` | 表结构 |
| `sql/README.md` | 这两张表目前的投产状态 |
| `.github/workflows/repository-governance.yml` | PR 与 main 上的 Maven verify |
| `deploy-pipline/compose/middleware/docker-compose.yml` | Broker 镜像标签 |
