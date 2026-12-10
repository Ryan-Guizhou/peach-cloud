# peach-mongo

[English](README.en-US.md) | 中文

`peach-mongo` 提供 MongoDB 自动配置和统一访问入口，业务通过 `peach-mongo-starter` 接入。公开入口是自动装配的 `IMongoService`（`MongoTemplate` 封装）。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-mongo-autoconfigure` | Mongo 配置、自动装配和 `IMongoService` 契约 |
| `peach-mongo-starter` | 业务接入依赖入口 |
| `peach-mongo-quickstart` | 审计日志场景下的最小能力验证 |

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-mongo-starter</artifactId>
</dependency>
```

**Starter 运行依赖：** `peach-mongo-starter` 明确引入 MongoDB Spring Data 客户端；`PageInfo` 是公开返回类型，因此仅保留 PageHelper 核心依赖（6.1.0），不引入其 MyBatis Spring Boot Starter。仅引入 `peach-mongo-autoconfigure` 不保证拥有 MongoDB 客户端。缺少可用数据库时不能把运行时读写视为已通过验证。



最小配置：`peach.mongo.uri`；URI 未带库名时再配 `peach.mongo.database`。事务默认关闭（`peach.mongo.transaction.enabled=false`），开启需要副本集或分片集群。

可运行示例在 `peach-mongo-quickstart`，通过 `IMongoService` 做读写、更新、分页、计数和删除。

## 边界

- Starter 不部署 MongoDB。
- Mongo URI、账号和密码必须来自安全配置来源，不写入 README 或源码。
- 通用访问接口不替代业务聚合查询、索引和数据生命周期设计。
- `updateOne` / `updateMany` 的更新文档必须使用 `$set` 等操作符。
- 文档结构演进需要明确旧数据兼容和迁移策略。
