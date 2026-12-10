---
name: using-peach-redis
description: 为业务增加缓存、失效、计数、分布式锁、防重复、Stream、延迟队列或 Bloom 时使用，也用于调整 Redis 客户端、键与序列化。
---

# Peach Redis And Redisson

常用接入与细化场景见 [使用样例](references/patterns.md)，按当前目标读取。

在调用方 POM 里按 [依赖选择](references/usage.md#业务接入) 核对目标 starter。先查同模块的 key、TTL 和 cacheResolver 约定，原子操作按现有接口的实际语义选用。

## 按场景选择能力

| 当前目标 | 入口与容易忽略的边界 |
| --- | --- |
| Spring Data Redis/Jedis 基础连接 | `peach-redis`；不会顺带创建 RedissonClient |
| String/Hash 等封装操作 | `peach-redis-tool` 的 `RedisDao`；scan 的 count 是批次提示，不是全局返回上限 |
| 应用缓存 | 优先现有多级缓存和模块 cacheResolver；原子 Lua/认证状态不能机械换成缓存注解 |
| 分布式锁 / 接口防重复 | 对应 Redisson 封装；不替代 DB 唯一性，核对代理和事务先后 |
| 可靠异步处理 | 按需求选择 Stream 或延迟队列；不能用 Pub/Sub 代替可靠投递 |
| Codec、key、拓扑变化 | 查当前底座/配置及直接调用方，先确认兼容性，不复制历史 RedisConfig |

## 核心不变量

- key 有稳定应用/业务命名空间；多租户/多用户数据包含隔离维度，敏感参数不原文入 key。
- 缓存明确 TTL、失效、回源和一致性策略；多级缓存承认本地失效传播存在窗口。
- Redis Stream、延迟队列等消费者必须业务幂等，并明确 ACK、重试、积压和死信/补偿治理。
- 分布式锁只覆盖最小临界区，等待小于上游超时；锁不能替代数据库唯一约束、事务或业务状态校验。
- 布隆过滤器“可能存在”必须回查权威数据源，不能直接用于授权、余额、唯一性最终判断。
- 禁止在线请求 `KEYS *`、无边界 scan 或大范围同步删除。
- Pub/Sub 不作为可靠消息保证；队列消息不能假设绝不重复或丢失。
- RedissonClient/连接资源统一生命周期，不为单个业务创建独立客户端。

历史 `redission`、`DistrbutedLock` 等拼写只做兼容，不作为新命名模板。具体配置和已知限制按需读取现有 `references/usage.md`。

## 完整示例入口

[家族 README](../../../peach-middleware/peach-redis/README.md) 写依赖、调用和失败语义。可运行示例在 `peach-redis-quickstart`，该目录不放 Markdown。profile 与 Nacos `peach-quickstart.yml` 见仓库根 README。业务接入仍使用原有能力属性前缀，不把示例开关复制到生产业务。Mock 只隔离测试，不能据此推断真实依赖已装配或已完成投递。

## 使用后增量自查

修改文件后、交付前，只对本次差异及直接关联契约逐项自查，跳过不涉及的条目。范围内问题直接修正；新增边界再确认。不生成例行证据清单，也不因此运行构建、测试、服务或全仓扫描。

- [ ] 对本次每类 key 检查应用/租户/业务隔离、TTL、Codec 和读写一致性；原子条件写入与计数没有被拆成多次命令。
- [ ] 缓存修改沿代理入口检查 cacheResolver、缓存名/key、回源、空值和提交后的失效；不能用自调用或一次删除宣称强一致。
- [ ] 锁/防重复修改检查稳定键、等待预算、所有权、释放和事务顺序；冲突不能降级为无锁执行。
- [ ] Stream / 延迟队列检查业务完成、ACK、认领、重试、死信和补偿；重放前核查幂等，不用 Pub/Sub 代替可靠投递。
- [ ] Bloom 检查输入类型与 SPI 注册、命名/编码兼容和权威回查；清理只覆盖本次明确归属的数据，不做无界扫描。
- [ ] 核对真实配置和演示开关，测试夹具没有进入运行入口；本次失败路径和资源生命周期在代码/手册中都有具体处理。
