# peach-auth

[English](README.en-US.md) | 中文

最后更新时间：2026-07-03  
artifactId：`peach-auth`  
类型：认证与权限业务域聚合模块

## 模块定位


`peach-auth` 承载用户、角色、菜单、资源、路由权限、登录态和用户操作日志相关能力。它提供实体模型、领域服务、REST 接口、OpenFeign 外部接口、操作日志注解能力和可启动服务。

本模块解决：

- 认证域核心数据模型和服务分层。
- 登录、用户、角色、菜单、资源、路由等 REST 入口。
- 面向其他服务的角色、路由等外部查询接口。
- `@UserOperLog` 操作日志采集入口。

本模块不解决：

- 网关过滤、统一鉴权拦截和网关路由转发，相关逻辑位于 `peach-gateway` 与 `peach-satoken`。
- Sa-Token、Redis、数据库等基础设施部署。
- 生产密码策略、限流、风控、审计归档等完整安全治理。

## 子模块

| 子模块 | 职责 |
| --- | --- |
| `peach-auth-common` | 认证域公共常量、工具和共享对象 |
| `peach-auth-entity` | DO、DTO、QO、VO 等认证域模型 |
| `peach-auth-service` | 用户、角色、菜单、资源、登录、权限等领域服务 |
| `peach-auth-rest` | 内部 REST 接口和外部 REST 适配入口 |
| `peach-auth-external/peach-auth-openfeign-external` | 面向其他模块的 OpenFeign 客户端 |
| `peach-auth-external/peach-auth-log-external` | 用户操作日志注解、枚举和外部能力 |
| `peach-auth-launch` | Spring Boot 启动模块 |

## 关键入口

| 类型 | 路径 |
| --- | --- |
| 启动类 | `peach-auth-launch/src/main/java/com/peach/auth/launch/PeachAuthServiceApplication.java` |
| 配置文件 | `peach-auth-launch/src/main/resources/application-dev.yml` |
| REST 包 | `peach-auth-rest/src/main/java/com/peach/auth/rest` |
| 服务接口 | `peach-auth-service/src/main/java/com/peach/auth/service` |
| 实体模型 | `peach-auth-entity/src/main/java/com/peach/auth/entity` |
| OpenFeign | `peach-auth-external/peach-auth-openfeign-external/src/main/java/com/peach/auth/openfeign` |

## REST 能力

当前 REST 控制器覆盖以下入口：

| 控制器 | 路径前缀 | 说明 |
| --- | --- | --- |
| `LoginController` | `/auth` | 登录和认证相关入口 |
| `UserController` | `/auth` | 用户相关接口 |
| `RoleController` | `/auth/role` | 角色管理 |
| `MenuController` | `/auth/menu` | 菜单管理 |
| `ResourceController` | `/auth/resource` | 资源管理 |
| `RouterController` | `/auth/router` | 路由权限 |
| `FileController` | `/auth/file` | 认证域文件相关入口 |
| `RoleExternalController` | `/auth/external` | 外部角色查询接口 |
| `RouterExternalController` | `/auth/external` | 外部路由查询接口 |

## 运行机制

1. `peach-auth-launch` 启动服务并加载当前 profile 的配置。
2. REST 层接收登录、用户、角色、菜单、资源、路由等请求。
3. Service 层组织认证域业务逻辑，并通过 DAO 访问数据库。
4. 外部模块通过 `peach-auth-openfeign-external` 或网关路由访问认证能力。
5. 使用 `@UserOperLog` 的业务动作会进入操作日志链路，具体持久化依赖服务实现和数据库配置。

## 配置说明

- 启动配置位于 `peach-auth-launch/src/main/resources/application-*.yml`。
- 本地、Docker、生产环境分别使用 `dev`、`docker`、`prod` profile。
- 数据库、Redis、Nacos、Sa-Token 参数需要结合运行环境配置，不能把生产密钥写入仓库。
- 权限缓存和会话持久化依赖外部 Redis / Sa-Token 配置是否正确。

## 边界与限制

- 认证域提供权限数据和登录接口，但网关侧鉴权是否放行由网关和 Sa-Token 配置决定。
- 外部接口面向服务间调用，不应直接暴露为无鉴权公网接口。
- 操作日志只能记录进入注解切面的调用，无法覆盖绕过 Spring Bean 或未标注注解的行为。
- 登录支持平台验证码设置和失败锁定。部署时核对登录限制、密码复杂度及会话时长。

## 构建与验证

```bash
mvn -f "peach-auth/pom.xml" clean package -DskipTests -Pdevelopment
mvn -pl peach-auth/peach-auth-launch -am clean package -DskipTests -Pdevelopment
mvn -pl peach-auth/peach-auth-launch -am -Dspring-boot.run.profiles=dev spring-boot:run
```

## 排障指南

| 现象 | 检查点 | 处理方式 |
| --- | --- | --- |
| 登录接口不可用 | `peach-auth-launch` 是否启动；网关路由是否指向认证服务 | 先直连认证服务端口验证，再检查 `peach-gateway` 路由 |
| 权限数据为空 | 数据库脚本是否执行；用户、角色、资源关系是否存在 | 检查 `sql/` 初始化脚本和认证域表数据 |
| OpenFeign 调用失败 | 服务名、Nacos 注册、Feign 配置是否正确 | 确认认证服务已注册，调用方引入 `peach-auth-openfeign-external` |
| 操作日志未记录 | 是否使用 `@UserOperLog`；调用是否经过 Spring 代理 | 检查注解位置、AOP 生效条件和日志服务实现 |
| 会话或权限缓存异常 | Redis、Sa-Token、序列化配置是否一致 | 检查 Redis 连接和 `peach-satoken` 相关配置 |


## 项目约定

- 后端文档统一遵循当前 peach-cloud 基线：Java 21、Spring Boot 3.5.4、Spring Cloud 2025.0.0、Spring Cloud Alibaba 2025.0.0.0。
- 前端文档仅适用于 peach-cloud-front，该目录是独立的 Vue 3 + Vite + TypeScript 工程，不属于 Maven reactor。
- 源码、脚本、SQL 和 Markdown 均保持 UTF-8 无 BOM；不要把 	arget/、.flattened-pom.xml、依赖缓存或 IDE 文件写入源码结构。
- README 中的命令、类名、配置项和示例必须能从当前仓库验证；不得写入真实密钥、token、私钥、生产密码、签名 URL 或完整敏感报文。


## 日志清理调度

在 IDEA 中使用现有应用入口和正常的 `dev`（或 `docker`）环境启动。任务处理器、清理服务和消费者均位于 `peach-auth-service`，复用现有日志 DAO。三个任务的首次登记定义、审计可信代理和 OpenAPI 配置统一位于 Nacos 的 `peach-auth.yml`；调度基础设施、受管 `scheduler` 虚拟线程组、RocketMQ 和 Outbox 也由 Nacos 管理。本地 YAML 仅保留启动和 Nacos 连接、导入配置。先导入集中配置再启动服务；消费者经受管执行器 Claim 后执行任务，auth 调度 demo 已移除。

服务启动后自动登记任务，可在任务管理查看定义和初始状态。业务服务与控制面需要共用可访问的 Nacos、Redis、MySQL Outbox 和 RocketMQ 环境。实际执行需在线验证。


## 任务自动登记

服务通过 `@PeachJob` 提供稳定的 `jobCode`、`jobName`，在 Nacos 的 `peach.scheduler.executor.jobs[handlerName]` 提供完整默认定义，包括周期、时区、误触发与并发策略、超时、重试和参数。控制面首次登记时校验定义并创建草稿任务；未声明任务身份的 Handler 仅登记能力和刷新心跳。声明了任务身份但缺少默认定义时启动失败。后续心跳不覆盖管理端已维护的周期、参数、启停或删除状态。同一 Handler 可关联其他任务；首次任务固定为草稿，由管理员启用。

## 功能定义维护

`POST /auth/function/list` 返回完整功能列表，按排序号、功能编码排序，供前端构建功能树。`/auth/resource/pageList` 支持功能编码、资源类型和编码/名称关键词 `keyword` 筛选。新增功能和资源时可省略 ID，由服务端生成。

功能编码创建后不可修改；上级不能形成环。删除功能前检查下级、资源、菜单、路由及授权引用；已有授权的资源不可删除或修改编码/类型。功能与资源的维护使用事务和功能行锁；其他模块直接写入关联表时仍须遵守引用约束。

已有环境执行 [迁移 SQL](../sql/migrations/20261122_function_definition.sql) 并重新登录。`FunctionDefinitionTest` 覆盖服务规则；显式设置 `PEACH_FUNCTION_DB_SMOKE=true` 后，`FunctionDefinitionDatabaseTest` 从 Nacos 在内存读取数据源配置，在 MySQL 验证流程并回滚所有测试写入。

## 登录审计与功能分类

提供独立事务登录审计、按机构隔离的只读查询。操作、授权、登录日志通过三个 Peach Scheduler 任务统一保留六个自然月，首次登记为草稿，索引迁移后由管理员启用。功能树按功能列表根、系统设置、日志审计、文件与存储、任务调度组织。升级步骤、清理策略、权限与采集边界以本节和 Nacos `peach-auth.yml` 为准。

## 角色、路由与操作日志

角色工作区支持功能与资源原子授权、成员维护、默认菜单及校准预览；路由支持组合筛选。操作日志补全机构映射并保留失败批次重试。迁移、生效与可靠性边界以本节和 Nacos `peach-auth.yml` 为准。

## 预制管理员与资源授权

初始化数据包含 `DEFAULT` 默认机构、`admin` 账号及各机构内的 `RL0001` 系统管理角色。完整权限以功能、资源和角色绑定记录保存；登录、网关和管理服务均不按账号名直接放行。新建机构时，同一事务建立 `admin` 的机构及角色绑定并补齐授权；通过管理接口新增功能或资源时，为预制管理角色补齐有效授权。直接执行 SQL 新增定义时须同时维护授权记录。

普通用户在当前机构内取得所绑定角色的权限并集。菜单和路由取决于功能授权，前端页面和按钮使用数据库配置的按钮资源；接口访问由网关按 HTTP 方法和路径匹配数据库授权生成的 API 资源缓存，不在业务方法上另行声明权限注解或绑定按钮权限码。业务服务通过 Same-Token 校验调用来源，并保留机构归属、目标对象、资源有效性和事务约束。查询可见当前机构的相关数据，不以创建人过滤；机构目录与全局功能、菜单、路由、资源定义由对应管理权限控制。持有授权管理接口资源的用户可以转授权限，初始完整管理权限只绑定 `admin`。

用户创建时由服务端生成 ID、绑定当前机构，初始无角色，由管理者分配角色后取得业务权限。机构编码、账号和角色编码创建后保持不变。默认机构和当前机构不能删除或停用；其他机构删除时逻辑停用其机构绑定、角色及授权，保留用户账号和业务历史。账号删除、停用或重设密码后退出其登录态。

当前开发版本使用 Flyway V1 创建完整结构与种子，修改基线后须按 [数据库模块说明](../peach-database/README.md) 使用新的空开发 schema。旧库校验和不匹配时会阻止启动，不通过 repair 或修改历史记录绕过；需要保留的数据先备份并单独核对迁移。认证服务、网关与前端部署后重新登录。[手工增量脚本](../sql/migrations/v1_administrator_authorization.sql) 供审阅结构与授权差异，要求已有 `admin` 账号，不修改密码或其他用户授权，不能代替 Flyway 校验或作为当前旧库的启动升级步骤。凭证与加密联系字段扩容涉及 MySQL DDL 独立提交。

授权保存、定义变更和机构状态变更在数据库提交后刷新 API 权限缓存。缓存刷新失败会返回失败，此时数据库可能已经提交，应恢复缓存服务并刷新自身权限或重新登录；角色授权重试前先重新读取修订号。前端“刷新权限”更新机构列表、菜单、路由和按钮，其他在线用户也通过该入口或重新登录更新界面。机构切换校验目标机构的有效绑定；禁用或删除的功能、资源不进入有效授权结果。

## 导航与权限缓存

可选任务 auth.login-config.warmup 从 Setting 加载公开登录配置并复查缓存。验证码校验直接查询 Setting。

导航定义按已授权功能集合缓存，菜单与路由修改提交后失效整个导航范围。实际授权独立执行。

授权变更在提交后刷新受影响用户。停用、删除或修改密码时同时安排退出登录和缓存清理。提交后刷新失败会向调用方报错，此时数据库已提交，需在 Redis 恢复后核对并重新刷新受影响权限。

## 登录会话与验证码

公开注册已关闭，账号由管理员创建。登录页仅按选择记住账号。按回车或点击登录后，页面根据当前策略弹出验证码，通过后自动提交。

账号跨设备、机构共用一个登录名额。同一会话的多个标签页可以继续使用。已有有效会话时，密码和验证码通过后，`/auth/login` 返回业务码 `LOGIN_CONFIRM_REQUIRED` 和 `data.confirmationId`。取消时不发请求。确认后在 60 秒内将原请求（包括原密码密文和验证码回执）与 `confirmationId` 一起提交到同一接口。凭证只可消费一次，失效时返回 `LOGIN_CONFIRM_EXPIRED`。其他设备抢先登录时须重新确认。

登录失败计数对唯一匹配的账号使用用户 ID，未识别或有歧义的输入使用账号摘要。会话替换只撤销旧端凭证与会话数据，保留业务缓存。用户资料按用户 ID 映射，机构接口授权按用户 ID 和机构 ID 隔离。

认证服务按用户 ID 获取 Redisson 锁，初始化新会话并替换旧凭证后才返回新 Token。主动退出只注销发起请求的凭证。旧端通过 WebSocket 或下一次 HTTP 请求获知失效。机构切换沿用当前凭证。

升级时应用至 V14，将两份部署模板中的 Sa-Token 和网关白名单变更同步到实际 Nacos，统一升级认证节点。所有节点须连接同一个 Redis。部署本身不清理既有会话，用户下次登录并确认后替换历史凭证。登录设置的配置边界详见 [Guide](../docs/platform-settings-guide.md)。

## 审计积压

`peach.audit.backlog` 统计进程内排队记录和等待重试的批次。停机时最多追加五批，每批最多 200 条，遇到失败停止并记录剩余数量。进程异常退出仍可能丢失未入库记录。

每个进程的队列上限为 10,000 条，另保留失败待重试批次。入队最多等待 20 毫秒，满载或等待中断时业务继续，本次审计记录不会入库。`peach.audit.not.enqueued` 按 `full` 和 `interrupted` 分别计数，持续拥塞期间每 30 秒最多告警一次。
