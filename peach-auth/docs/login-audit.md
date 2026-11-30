# 登录审计与功能导航

## 范围与数据流

功能树以“功能列表”为根，系统设置、日志审计、文件与存储、任务调度为一级分类。业务编码、角色授权和已有页面地址保持不变；登录快照只补齐已授权叶子的目录祖先。功能列表根不作为侧栏可点击页面；工作台、个人中心和消息中心保留为快捷入口。

```mermaid
sequenceDiagram
    participant B as 浏览器
    participant F as LoginAuditFilter
    participant A as 现有认证入口
    participant W as LoginLogWriter
    participant D as MySQL
    B->>F: 登录/主动登出/验证码校验
    F->>A: 创建白名单审计上下文
    A-->>F: 认证结果与固定原因码
    F->>W: 不含凭据的事件记录
    W->>D: REQUIRES_NEW 独立事务提交
    F-->>B: 原认证结果
```

成功登录记录已确认的用户、租户、机构；失败尝试不采用请求中的租户或机构声明。无法确认归属的事件仅平台审计权限可见。验证码成功不重复记日志；验证码失败单独记录。仅记录主动登出，不新增会话过期、强制下线事件。

## API 与权限

- `POST /auth/loginLog/pageList`：`pageNum`、`pageSize`（最大100）、`scope`（`TENANT` 或 `UNASSIGNED`）、`account`（完整账户精确匹配）、`result`（`SUCCESS`/`FAILED`）、`eventType`（`LOGIN`/`LOGOUT`/`CAPTCHA`）、`ipAddress`（精确匹配）、`startTime`、`endTime`。
- 时间字段均为字符串，固定格式 `yyyy-MM-dd HH:mm:ss`，包括响应的 `occurredAt` 与请求的 `startTime`、`endTime`。服务端校验实际日期和格式后按字符串比较。默认最近7天，单次范围最多90天；查询和详情均不返回保留期外的记录。
- `GET /auth/loginLog/selectById?logId=...`：详情再次校验归属，不能凭主键跨租户读取。
- `loginLog:view`：当前租户查看权限。`loginLog:platform`：额外查询未归属事件；不因此获得其他租户的记录权限。两个 API 仍须具备各自网关 API 资源授权。
- 没有日志新增、修改、手工删除或导出 API。

数据库保存脱敏账户及精确查询摘要；摘要不序列化到响应。账户、User-Agent、来源地址均有限长处理；只保存浏览器/系统类别。密码、Token、验证码、原始请求体和原始 User-Agent 不进入审计记录。追踪ID优先使用有效服务端 MDC traceId，否则生成请求ID并在当前请求 MDC 中使用，完成后恢复原上下文。

## 配置与运维

```yaml
peach:
  auth:
    login-audit:
      trusted-proxies: []
```

默认只记录直连对端地址。确需采信 `X-Forwarded-For` 时，将网关直连对端的确切 IP 加入 `trusted-proxies`；从右向左剥离可信代理，遇到首个不可信跳点即停止，不接受任意客户端提供的最左地址。未配置时看到的可能是网关IP，不应将其解释成用户公网IP。

操作、授权、登录日志统一固定保留六个自然月，不等同于180天。每轮以应用服务器本地时间减六个月、截断到秒作为固定截止点，仅物理删除严格早于截止点的记录，保留截止点及之后的数据。登录日志查询使用同一保留策略，单次查询跨度仍不超过90天。原 `peach.auth.login-audit.retention-days`、`cleanup-cron` 已移除，旧配置不再生效；升级前应从配置中心删除这些旧项。

| Handler | 任务编码 | 首次登记的时间（Asia/Shanghai） | 数据表 |
| --- | --- | --- | --- |
| `operationLogRetention` | `auth_operation_log_retention` | 每日03:00 | `USER_OPER_LOG` |
| `authorizationLogRetention` | `auth_authorization_log_retention` | 每日03:10 | `PEACH_AUTH_LOG` |
| `loginLogRetention` | `auth_login_log_retention` | 每日03:20 | `PEACH_LOGIN_LOG` |

首次登记定义来自 Nacos 的 `peach-auth.yml`，以 `DRAFT` 状态进入调度平台；心跳不覆盖已登记任务的管理配置。首次策略为 `SKIP` 错过触发、不并发执行同一任务（`DISALLOW`）、60秒执行超时、最多1次尝试。数据库初始化和配置导入完成后，由有调度权限的管理员启用；失败后可再次触发或等待下一轮。处理器固定日志类型和保留期，忽略外部任务参数，无额外 HTTP 删除接口。正式命令消费者保留既有消费组，通过执行器完成 Claim/Lease 和结果上报；`peach.scheduler.enabled=false` 时关闭。

每个任务仅执行一条 `DELETE FROM 固定日志表 WHERE 时间列 < #{cutoff}`，直接删除全部匹配记录，不设置 `LIMIT`、排序或循环。时间列直接与固定格式的截止时间字符串比较，能够使用对应时间索引。单次删除使用 `REQUIRES_NEW` 独立事务，事务及 SQL 设置30秒超时，失败时回滚整次删除。已中断时不开始 SQL；执行中的 JDBC 超时和取消仍依赖驱动与数据库响应。大量积压时，单次删除可能持锁较久并产生较大 undo/redo，应安排在低峰执行。重复清理保留截止点及之后的数据；不保证不同任务定义之间互斥。

删除数量、截止时间与日志类型记录为汇总日志，不记录日志内容、身份信息或数据库异常文本。数据库异常返回 `RETENTION_FAILED`，中断返回 `INTERRUPTED`，均可在调度执行记录中查看；成功代表本次 DELETE 及其事务提交成功。

三类日志均使用字符串时间列，写入格式统一为 `yyyy-MM-dd HH:mm:ss`。操作与授权日志新增时间与主键索引；登录日志复用已有 `(OCCURRED_AT, LOG_ID)` 索引。SQL 只按时间字符串比较，不额外校验历史数据格式；启用前应核对历史数据是否符合规范、执行计划、磁盘与锁等待。所有 auth 实例应使用与日志写入一致的时区；调度时区只影响触发时刻。

审计写入失败输出 ERROR 告警且不改变认证返回；当前无持久化补偿队列，因此存储故障期间可能丢失审计记录。网关提前拒绝、尚未到达 auth 应用的请求不由此过滤器采集。

## 升级与验证

项目尚未上线，本次将最终表结构整理为共享 Flyway V1，启动时创建新的空开发库。此前开发 V1 的校验和已经变化；请先备份有用数据，再配置新空 schema，不提供原库自动升级、clean、repair 或历史校验和改写。操作边界见 [数据库初始化](../../peach-database/README.md)。`sql/migrations/` 仅保留历史参考，不是本次启动步骤。MySQL DDL 可能隐式提交，失败后核对实际结构和历史，不保证整体回滚。

V1 直接创建登录日志时间列 `OCCURRED_AT VARCHAR(19)`，统一格式为 `yyyy-MM-dd HH:mm:ss`，同时包含操作与授权日志的时间清理索引。原开发 V2/V3 已合入 V1，不再单独执行；不会自动转换旧库或清理旧库数据。先将 `deploy/nacos/config/peach-auth.yml` 导入目标 Nacos，再启动新版本 auth，核对草稿任务后启用清理。仓库两套 Nacos 模板同步维护；本次修改不会直接发布到运行中的 Nacos。

V1 系统种子包含登录日志查看资源和默认管理员授权；未归属事件的平台权限仅初始化到默认平台租户、默认机构的系统管理员。其他审计人员须通过现有授权流程显式分配。

更新后重启 auth 服务，退出并重新登录以获取新的菜单、路由和权限快照。浏览器主动登出会先调用服务端接口，失败时保留当前会话供重试。

回归入口：`LoginAuditTest`、`LoginAuditAuthenticationTest`、`LoginMenuHierarchyTest`；设置 `PEACH_LOGIN_AUDIT_DB_SMOKE=true` 启用 `LoginAuditDatabaseTest`。数据库测试验证独立事务和清理回滚，最终移除测试记录。构建前端后运行 `python scripts/login-audit-smoke.py`（Chrome、Python `websocket-client`），验证本地接口测试数据下的页面流程。

任务及清理逻辑位于 `peach-auth-service`，删除 SQL 分别维护在现有 `UserOperLogDao`、`AuthLogDao`、`LoginLogDao` 的 XML 中，不额外创建清理 DAO。

## 本次未实现

系统日志留待 Loki 接入，不添加空页面。现有密码校验实现按要求保持不变；日志反映当前认证链路给出的结果，不能作为密码校验实现已经修正的证明。
