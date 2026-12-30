# peach-setting

[English](README.en-US.md) | 中文

最后更新时间：2026-07-03  
artifactId：`peach-setting`  
类型：系统配置业务域聚合模块

## 模块定位

`peach-setting` 提供全平台共用的字典、值集、快码（业务参数）、多语言及 IP 白名单，并管理按机构授权分发的公告。它面向业务系统提供配置数据维护、查询和服务间调用入口。

本模块解决：

- 字典和值集数据管理。
- 通知公告类配置维护。
- 多语言消息配置维护。
- 系统配置服务启动、REST 接口和 OpenFeign 外部接口。

本模块不解决：

- Nacos 配置中心的配置发布和动态刷新治理。
- 业务服务所有配置项的集中托管。
- 国际化资源的前端渲染策略和客户端缓存策略。

## 子模块

| 子模块 | 职责 |
| --- | --- |
| `peach-setting-common` | 系统配置域公共对象和常量 |
| `peach-setting-entity` | 字典、值集、通知、多语言等实体模型 |
| `peach-setting-service` | 系统配置领域服务和数据访问 |
| `peach-setting-rest` | REST 接口 |
| `peach-setting-openfeign-external` | 面向其他服务的 OpenFeign 接口 |
| `peach-setting-launch` | Spring Boot 启动模块 |

## 关键入口

| 类型 | 路径 |
| --- | --- |
| 启动类 | `peach-setting-launch/src/main/java/com/peach/setting/launch/PeachSettingApplication.java` |
| 配置文件 | `peach-setting-launch/src/main/resources/application-dev.yml` |
| REST 包 | `peach-setting-rest/src/main/java/com/peach/setting/rest/internal` |
| 服务包 | `peach-setting-service/src/main/java/com/peach/setting/service` |
| OpenFeign | `peach-setting-openfeign-external/src/main/java/com/peach/setting/openfeign` |

## REST 能力

| 控制器 | 路径前缀 | 说明 |
| --- | --- | --- |
| `DictController` | `/setting/dict` | 字典配置 |
| `ValueSetController` | `/setting/valueSet` | 值集配置 |
| `NoticeController` | `/setting/notice` | 通知配置 |
| `MultiMessageController` | `/setting/multiMessage` | 多语言消息配置 |

## 运行机制

1. `peach-setting-launch` 启动服务并加载环境配置。
2. REST 层接收配置维护和查询请求。
3. Service 层处理配置数据的校验、查询和持久化。
4. 其他服务通过 OpenFeign 模块查询配置数据。
5. 公共配置按已提交版本缓存，并在提交后发布语言和网关策略快照；公告通过持久接收记录与 WebSocket 提醒触达。

## 配置说明

- 启动配置位于 `peach-setting-launch/src/main/resources/application-*.yml`。
- 数据库、Nacos、Redis 等连接参数需要按 profile 配置。
- 当前配置写入成功以新版本发布完成为边界；调用方不得自行增加不核对版本的旧数据缓存。

## 边界与限制

- 本模块管理业务配置数据，不替代 Nacos 这类应用配置中心。
- 发布失败可能发生在数据库已提交后，接口返回失败并保留待发布状态；重试新增前先核对记录。
- 多语言提供前后端分类资源，项目 Vue 前端负责即时语言切换；公告内容不进入公共语言包。
- 外部接口需要服务间认证或网关保护，避免被未授权调用。

## 构建与验证

```bash
mvn -f "peach-setting/pom.xml" clean package -DskipTests -Pdevelopment
mvn -pl peach-setting/peach-setting-launch -am clean package -DskipTests -Pdevelopment
mvn -pl peach-setting/peach-setting-launch -am -Dspring-boot.run.profiles=dev spring-boot:run
```

## 排障指南

| 现象 | 检查点 | 处理方式 |
| --- | --- | --- |
| 字典查询为空 | 公共数据迁移、编码与启用状态是否正确 | 检查 PLATFORM 数据与查询参数 |
| 配置发布失败 | 版本发布状态、Redis 与补偿任务是否可用 | 核对待发布状态并重试发布 |
| 多语言消息缺失 | 语言编码、消息 key、默认语言是否存在 | 补齐配置记录并检查前端语言选择 |
| Feign 调用失败 | 服务注册、接口依赖、Nacos 是否正常 | 检查 `peach-setting-openfeign-external` 和服务状态 |
| 生产配置泄漏 | 是否把应用密钥当作业务配置维护 | 敏感配置应放入安全配置体系，不写入普通配置表 |


## 项目约定

- 后端文档统一遵循当前 peach-cloud 基线：Java 21、Spring Boot 3.5.4、Spring Cloud 2025.0.0、Spring Cloud Alibaba 2025.0.0.0。
- 前端文档仅适用于 peach-cloud-front，该目录是独立的 Vue 3 + Vite + TypeScript 工程，不属于 Maven reactor。
- 源码、脚本、SQL 和 Markdown 均保持 UTF-8 无 BOM；不要把 	arget/、.flattened-pom.xml、依赖缓存或 IDE 文件写入源码结构。
- README 中的命令、类名、配置项和示例必须能从当前仓库验证；不得写入真实密钥、token、私钥、生产密码、签名 URL 或完整敏感报文。


## 调度联调案例

在 IDEA 中使用现有应用入口和正常的 `dev`（或 `docker`）环境启动。本地 application YAML 保留启动与 Nacos 导入配置；调度、受管 `scheduler` 虚拟线程组、RocketMQ、Outbox 和任务默认定义由 Nacos 管理。服务自动登记 `settingSchedulerDemo`、发送心跳并消费执行命令，经受管执行器 Claim 后执行。案例仅返回成功，不修改业务数据。可通过 `PEACH_SCHEDULER_DEMO_ENABLED=false` 关闭测试 Handler；执行命令消费者继续承载配置补偿任务。

服务启动后自动登记任务，可在任务管理查看定义和初始状态。业务服务与控制面需要共用可访问的 Nacos、Redis、MySQL Outbox 和 RocketMQ 环境。实际执行需在线验证。


## 任务自动登记

服务通过 `@PeachJob` 提供稳定的 `jobCode`、`jobName`，在 Nacos 的 `peach.scheduler.executor.jobs[handlerName]` 提供完整默认任务定义，包括周期、时区、误触发与并发策略、超时、重试、参数和初始状态。控制面首次登记时校验定义并创建任务；元数据缺失时只登记 Handler 和刷新心跳，不创建占位草稿。后续心跳不覆盖管理端已维护的周期、参数、启停或删除状态。同一 Handler 仍可关联其他任务。初始状态由集中配置维护。

## 启动与缓存预热

启动模块使用 [peach-initialize](../peach-component/peach-initialize/README.md)。必要任务 `setting.snapshot.publish` 先检查两份快照，按需发布。失败时记录异常并允许原发布任务补偿。手动刷新仍强制发布。

Setting 的 Nacos 配置中，`setting.login-config.warmup` 默认开启。通过 `peach.setting.cache-warmup.dictionary-codes` 和 `peach.setting.cache-warmup.value-set-codes` 指定高频平台编码列表，默认均为空。对应可选任务为 `setting.dictionary.warmup` 和 `setting.value-set.warmup`。登录任务独占 `AUTH_LOGIN_CONFIG`。每类最多接受 32 个去重编码，发起新查询的窗口为 5 秒。回源超过 500 条时拒绝写入截断列表。预热失败仍可正常按需查询。

## 公共配置与公告

值集页面增加快码（业务参数），字典项和翻译资源使用独立页签。公告提供卡片、授权受众、发布历史、撤回及阅读统计；白名单支持 IPv4/IPv6 单地址和 CIDR。登录设置（`F0034`）管理验证码开关与类型，品牌设置（`F0035`）管理标识、页签图标、版权与备案号；两组参数都存于快码，由专用入口维护，通用快码入口不能修改。品牌参数允许匿名读取，登录页在未认证状态下即可渲染标识与页脚。

需要保留数据的已有数据库需按离线迁移路径迁入当前 V1 新库，并刷新权限；补偿任务自动登记后，在任务管理启用 setting_publication_retry。允许重置开发数据时可经备份和明确授权后原地重新初始化。

配置服务连接池沿用默认自动提交语义，多步业务写入由 Spring 事务管理；不要在启动类全局关闭自动提交，否则独立 JDBC 消费确认与结果 Outbox 写入可能回滚。

详见 [Guide](../docs/platform-settings-guide.md)。
