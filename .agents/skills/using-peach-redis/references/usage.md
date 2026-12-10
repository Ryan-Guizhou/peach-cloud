# Redis / Redisson 按需源码导航

以下是当前目录和查证入口，不是固定默认值清单。按当前目标只读对应模块；禁止把旧 RedisConfig、历史缺陷或相邻模块能力当作当前事实。

## 业务接入

业务需求

核对调用方依赖

使用入口

键值、计数

`peach-redis-tool-starter`

`RedisDao`。计数与 TTL 必须按业务所需原子性选择已有方法

本地与 Redis 两级缓存

`peach-redis-multicache-starter`

沿用调用方的 cacheResolver、缓存名、key 与失效策略

分布式锁或接口防重复

`peach-redission-distributedlock-starter` 或 `peach-redission-repeat-starter`

使用现有注解或锁模板，核对 key 隔离及事务时序

Stream 或延迟执行

`peach-redis-stream-starter` 或 `peach-redission-delayqueue-starter`

确认消息键、消费完成、失败和恢复策略，再看对应 quickstart

预筛选查询

`peach-redission-bloomfilter-starter`

`BloomFilterService`，按业务契约回查权威数据

先检查调用方已经获得的依赖与 Bean，再确认是否需要引入新 starter。涉及缓存时同时定位读写和失效入口。修改键结构或 codec 时核对已有数据及并行运行的调用方。

## 先选独立底座

需要

当前源码入口

Spring Data Redis/Jedis

`peach-middleware/peach-redis/peach-redis-autoconfigure/` 的 `PeachRedisAutoConfiguration`、`PeachRedisProperties`

Redisson

`peach-middleware/peach-redission/peach-redisson-autoconfigure/` 的 `PeachRedissonAutoConfiguration`、`PeachRedissonProperties`

前者不创建 RedissonClient。检查拓扑、TLS、ACL、开关或用户 Bean 覆盖时追踪实际底座的属性和装配条件，不把两套客户端绑定为一个启用开关。

## 能力选择与查证点

以下 family 位于 `peach-middleware/peach-redis/` 或 `peach-middleware/peach-redission/`，实现通常在对应 `*-autoconfigure`，接入示例在同级 quickstart。

当前问题

模块 / 目标符号

应核对的语义

Redis 封装、scan、批量操作

`peach-redis-tool`：`RedisDao`、`RedisDaoImpl`、`RedisToolProperties`

实际方法、拓扑分支、匹配边界与扫描超时；count 不是全局结果限制

Caffeine + Redis 缓存

`peach-redis-multicache`：`MultiCacheManager` 与当前 cache 实现

TTL、失效传播、订阅恢复、codec；Pub/Sub 离线窗口不等于强一致

Stream 消费/恢复

`peach-redis-stream`：`MessageConsumer`、容器、`RedisStreamRecoveryProperties`

ACK 与业务完成先后、Pending 领取、失败恢复及条件装配

分布式锁

`peach-redission-distributedlock`：`DistributedLocker`、锁注解及切面

方法/类级匹配、代理自调用、锁释放与事务提交顺序

接口防重复

`peach-redission-repeat`：`RepeatLimit` 与切面

key 范围、过期时间、异常/释放行为

延迟队列

`peach-redission-delayqueue`：`DelayQueueContext`、`RedisDelayQueue`、Lua 与 `DelayQueueProperties`

入队/领取/ACK、租约、fencing、重试与积压；不能只看 API 推断故障保证

分段 Bloom

`peach-redission-bloomfilter`：`BloomFilterService`、`SegmentedBloomFilterService`

分段发现、扩容、计数和误判；命中后仍回查权威来源

## 用法与兼容边界

-   使用当前 family 的 README/quickstart 定位真实用法，不复制旧接口名、默认 TTL 或扫描实现结论。
-   key、codec、TTL、拓扑或 ACK 模型变化，从当前源码与调用方核对兼容性；未确认的迁移决策遵循根 AGENTS.md。
-   历史拼写只用于兼容。基于原生类型的命中不自动判违规：原子 Lua、认证状态及会话契约需看实际语义，不能机械换成普通缓存注解。
-   源码与现有测试可作取证资料；没有执行运行验证就不宣称故障切换、恢复或生产迁移已通过。本 reference 不授权启动 Redis 或运行专项测试。
