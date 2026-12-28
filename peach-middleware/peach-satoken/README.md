# peach-satoken

[English](README.en-US.md) | 中文

`peach-satoken` 封装 Peach Cloud 的 Sa-Token Web 与内部 Same-Token 接入能力。业务服务通过 `peach-satoken-starter` 使用统一认证基础设施。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-satoken-autoconfigure` | Sa-Token Web/Same-Token 配置与自动装配 |
| `peach-satoken-starter` | 业务接入依赖入口 |

```mermaid
flowchart LR
    App[业务服务] --> Starter[peach-satoken-starter]
    Starter --> Auto[peach-satoken-autoconfigure]
    Auto --> SaToken[Sa-Token Web]
```

## Redis Session 检索与有界 SCAN（Issue #57）

`PeachSaTokenDao#searchData` 已取消阻塞性 `KEYS`，改为带游标释放的 `SCAN`；Redis Cluster 将扫描全部主节点。查询返回唯一键的有序分页（`sortType=true` 为升序，反之降序）。`peach.satoken.dao.search-max-matches` 默认 `50000`，超过上限会显式失败，绝不静默截断；`size=-1` 仍表示请求全部匹配键，但受安全上限约束。该查询会扫描键空间，不宜用于高频业务请求，建议管理端限频并优先建立索引。

真实 Redis 7.2 的独立测试覆盖 Standalone 的排序、分页、TTL 和超限异常，以及 Sentinel/Cluster/TLS 下的查询；不会变更既有 Redis key、SaSession JSON 或 DAO 写入 API。SCAN 不是一致性快照，历史会话混合版本滚动验收仍需开展。

## Same-Token

业务服务只依赖 `peach-satoken-starter`，不要再单独引入 Sa-Token 官方 Starter。Servlet 应用在 `peach.satoken.same-token.enabled=true`（默认）时由自动配置注册拦截器：公开端点直接放行，其余请求调用 `SaSameUtil.checkCurrentRequestToken()`。公开端点来自 `peach.satoken.user-context.public-endpoints`，另可用 `peach.satoken.same-token.exclude-path-patterns` 排除路径。

网关注入 Same-Token。`peach-openfeign-starter` 的请求拦截器优先透传当前请求头里的 Same-Token，否则生成新的。不要再写一份重复的 Feign 拦截器或 MVC 拦截器。共享配置见 `deploy/nacos/config/peach-satoken.yml` 的 `sa-token.check-same-token`。Same-Token 只约束内部调用来源，不替代业务权限。Token 不写入日志。

共享 Redis 中的 Same-Token 到期后，网关和业务服务通过原子条件写入选定新的凭证。并发请求复用已写入的值。自定义存储或模板需自行保证跨实例一致性。

响应式网关不使用这套 Servlet 自动配置。

## 边界

- 登录、用户角色/机构/权限数据仍由业务认证域负责，Starter 不成为权限数据事实源。
- Same-Token 用于内部服务调用身份约束，不替代业务级 API 权限校验。
- Token、Same-Token、密码和认证响应中的敏感字段不得写入日志或示例。
- 网关和业务服务的职责必须区分：入口认证/粗粒度拦截与业务侧最终授权不能相互替代。
- Sa-Token 必须在 Web 请求上下文中调用；QuickStart 测试使用 MockMvc + `RANDOM_PORT`，禁止在无 Web 上下文中直接调用 `StpUtil`。

Servlet 自动配置增加已发布公共语言资源的响应适配，覆盖统一 Response 的正常与异常输出，保留业务状态码。详见 [Guide](../../docs/platform-settings-guide.md)。
