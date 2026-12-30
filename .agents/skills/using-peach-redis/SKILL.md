---
name: using-peach-redis
description: 为业务增加缓存、失效、计数、分布式锁、防重复、Stream、延迟队列或 Bloom 时使用，也用于调整 Redis 客户端、键与序列化。
---

# Peach Redis 与 Redisson

## 接入起点

查询缓存先定回源与失效，防重复先定业务结果与重试语义。[短窗口提交标记](references/patterns.md#带过期的重复提交标记)展示原子标记与持久业务幂等的边界。

在调用方 POM 里按 [依赖选择](references/usage.md#业务接入) 核对目标 starter。先查同模块的 key、TTL 和 cacheResolver 约定，原子操作按现有接口的实际语义选用。

## 按场景选择入口

| 当前目标 | 入口与容易忽略的边界 |
| --- | --- |
| Spring Data Redis/Jedis 基础连接 | `peach-redis`；不会顺带创建 RedissonClient |
| String/Hash 等封装操作 | `peach-redis-tool` 的 `RedisDao`；scan 的 count 是批次提示，不是全局返回上限 |
| 应用缓存 | 除网关外只用 Spring Cache 原生注解或 CacheManager，按需使用模块 CacheResolver；原子 Lua/认证状态不能机械换成缓存注解 |
| 分布式锁 / 接口防重复 | 对应 Redisson 封装；不替代 DB 唯一性，核对代理和事务先后 |
| 可靠异步处理 | 按需求选择 Stream 或延迟队列；不能用 Pub/Sub 代替可靠投递 |
| Codec、key、拓扑变化 | 查当前底座/配置及直接调用方，先确认兼容性，不复制历史 RedisConfig |

## 核心不变量

- key 有稳定应用/业务命名空间；多用户数据包含隔离维度，敏感参数不原文入 key。
- 缓存名表示一起失效的范围，Key 标识具体查询。使用全局 TTL，特殊值由 CachePolicyProvider 覆盖。回源用 @Cacheable(sync = true) 或 Cache.get(key, Callable)，不能拆成先 get 再 put。写事务通过 Cache.evict/clear 或 @CacheEvict 登记失效，同库事务提交后立即尝试，失败由持久记录重试。Pub/Sub 有传播窗口，关键判断查权威数据。
- Redis Stream、延迟队列等消费者必须业务幂等，并明确 ACK、重试、积压和死信/补偿治理。
- 分布式锁只覆盖最小临界区，等待小于上游超时；锁不能替代数据库唯一约束、事务或业务状态校验。
- BloomFilterManager 按名称取句柄。只有完整同步后的 DEFINITELY_NOT_EXIST 可以拦截，UNKNOWN 与 MIGHT_EXIST 必须回查权威数据源，不能直接用于授权、余额、唯一性最终判断。
- 禁止在线请求 `KEYS *`、无边界 scan 或大范围同步删除。
- Pub/Sub 不作为可靠消息保证；队列消息不能假设绝不重复或丢失。
- RedissonClient/连接资源统一生命周期，不为单个业务创建独立客户端。

历史 `redission`、`DistrbutedLock` 等拼写只做兼容，不作为新命名模板。具体配置和已知限制按需读取现有 `references/usage.md`。

## 按需资料

[Redis README](../../../peach-middleware/peach-redis/README.md) 与 [Redisson README](../../../peach-middleware/peach-redission/README.md) 写对应底座的依赖、调用和失败语义，可运行示例分别在 `peach-redis-quickstart` 与 `peach-redission-quickstart`。

## 使用后增量自查

- [ ] 对本次每类 key 检查应用/业务隔离、TTL、Codec 和读写一致性；原子条件写入与计数没有被拆成多次命令。
- [ ] 缓存修改沿代理入口检查 cacheResolver、缓存名/key、回源、空值和提交后的失效；不能用自调用或一次删除宣称强一致。
- [ ] 锁/防重复修改检查稳定键、等待预算、所有权、释放和事务顺序；冲突不能降级为无锁执行。
- [ ] Stream / 延迟队列检查业务完成、ACK、认领、重试、死信和补偿；重放前核查幂等，不用 Pub/Sub 代替可靠投递。
- [ ] Bloom 检查输入类型与 SPI 注册、命名/编码兼容和权威回查；清理只覆盖本次明确归属的数据，不做无界扫描。
- [ ] 核对真实配置和演示开关，测试夹具没有进入运行入口；本次失败路径和资源生命周期在代码/手册中都有具体处理。
