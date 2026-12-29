# peach-redission

[English](README.en-US.md) | 中文

`peach-redission`（保留历史 artifact/目录拼写）基于 Redisson 提供四个独立能力 Starter：分布式锁、延迟队列、布隆过滤器和防重复。共享 Redisson 基础契约位于 `peach-redission-common`。

## 组件定位与兼容性

**Redisson 是 Redis 之上的高级数据结构和协调客户端**；本项目的 `peach-redission` 是 Maven 聚合模块，提供分布式锁、提交防重、延迟队列和分段布隆过滤器。各能力以独立 Starter 形式提供，按需选用。历史目录、artifactId 与部分 Java 包名拼写为 `redission`，**不代表另一个客户端产品**。

**当前基线：** Java 21 / Spring Boot 3.5.4 / Redisson 3.50.0。Redisson 独立底座为 `peach-redisson-autoconfigure` 和 `peach-redisson-starter`，不依赖 Jedis；旧 `peach-redis-common` / `RedisConfig` 已从当前仓库移除。已有业务自行提供 `RedissonClient` 时，默认自动装配仍退让。见 [Issue #18](https://github.com/Ryan-Guizhou/peach-cloud/issues/18)。

当前队列 Starter 存在时 `peach.delay.queue.enabled` 默认为 `true`。旧协议尚未排空时，发布前必须显式设为 `false`。历史消息排空、外部业务 fencing 和 Redis 故障切换仍要在目标环境验收。

## Sentinel ACL 与 Cluster 保护（Issue #49）

独立 `peach-redisson-starter` 沿用 `peach.redis.mode / host / username / password`，新增可选 `peach.redis.sentinel-username`、`peach.redis.sentinel-password`，仅在 Sentinel 认证信息与数据节点不同时配置；默认空值保持旧行为。Redisson TLS 的开关仍为 `peach.redis.redisson.ssl-enable`（与 Jedis 的 `peach.redis.ssl-enabled` 不同）。Cluster 不支持数据库非零值，本配置会启动失败而非悄悄落在数据库 0。实际生产 ACL、证书与故障切换仍需环境验收。两份 Nacos 模板保持相同键名，禁止写入真实凭据。

**DelayQueue 业务执行器：** 自动消费的业务 `ConsumerTask.execute` 使用 `peach-virtual-thread` 的固定业务组 `delayqueue-worker`，不再创建专用平台工作线程池。独立平台调度线程只用于轮询和心跳（基础设施，不执行业务）。Starter 会校验该组存在；推荐 `max-concurrency` 与 `peach.delay.queue.worker-count` 一致、`max-pending: 0`、`backpressure: REJECT`，防止 Redis 已认领消息在本地排队超出租约。示例：`peach.virtual-thread.groups.delayqueue-worker.max-concurrency=4`；缺失业务组会在启动时失败，不会回退到原线程池。显式调用 `pollOnce` 仍在调用方线程同步执行，适用于人工运维验证。

## 完整能力矩阵

| 能力 / Starter | 对外入口 | 当前功能 | 典型用途 | 当前限制 |
| --- | --- | --- | --- | --- |
| Redisson 客户端底座 / `peach-redisson-starter` | `RedissonClient` / `PeachRedissonAutoConfiguration` | 独立 Redisson 客户端装配、支持 single/Sentinel/Cluster、SSL、连接池和自定义 Bean 退让 | Redisson-only 服务 | 保留 `peach.redis.*` 配置与 JsonJacksonCodec，生产 TLS/多拓扑需单独集成验证 |
| 基础支撑 / `peach-redission-common` | `RedissionDataHandle`、`LockInfoHandleFactory`、`LocalCacheLock` | Redisson KV 封装、锁名解析、局部互斥支撑 | 锁/防重内部共享组件 | 不创建客户端；TimeUnit 精度与持锁对象生命周期已修复；固定 256 个本地锁条带可能造成不同 key 竞争 |
| `peach-redission-distributedlock-starter` | `@DistrbutedLock`、`DistributedLockTemplate`、`DistributedLocker` | 可重入、公平、读写锁策略；注解和编程式保护；锁等待超时 | 库存、账户状态、调度协调 | `@DistrbutedLock` 保留历史拼写；看门狗/显式 lease 的语义必须区分；关键操作还需数据库约束 |
| `peach-redission-repeat-starter` | `@RepeatLimit` | 同业务 key 限制并发或成功后窗口防重 | 下单、提交表单、避免重复执行 | 成功标记持久化失败会抛出结果不确定异常；必须先核对持久业务状态，不能盲目重试 |
| `peach-redission-delayqueue-starter` | `DelayQueueContext`、`ConsumerTask`、`RedisDelayQueue` | 唯一可靠 Lua 队列：原子认领、心跳租约、fencing ACK、有界重试、DLQ 与重放；支持主题分区 | 订单超时、延迟通知 | 切换前须排空历史 Redisson 队列；at-least-once，不承诺 exactly-once |
| `peach-redission-bloomfilter-starter` | `BloomFilterService`、`BloomStatus`、`KeyNamingStrategy` / `BloomScalePolicy` / `CodecProvider` SPI | 成员预判、批量添加/查询、分段扩容、状态/清理、SPI 扩展 | SKU、内容去重预过滤 | 分段计数已按段隔离，旧计数通过位图近似回填，段目录每次从 Redis 获取；Bloom 仍不能替代权威数据源 |

### 如何选择

- **锁：** 对多个服务实例的同一资源使用 `DistributedLockTemplate` 或注解；临界区外部副作用需要幂等/状态版本控制。
- **提交防重：** `@RepeatLimit` 针对短时间重复请求；支付/订单创建必须保留数据库唯一约束与幂等记录。
- **延迟任务：** `DelayQueueContext` 统一使用当前可靠队列。推荐传入稳定消息 ID 的重载进行去重；发布前必须先排空历史 Redisson 队列。
- **分段元数据兼容：** 新分段计数键包含分段名；旧共享计数键保留用于回滚。旧段首次访问会用 Bloom 位图 `count()` 估计真实数量（这是近似值）；段目录不再使用无法跨节点失效的本地快照。升级时应验证新旧实例并存及回滚。
- **大规模成员预判：** Bloom Filter 可减少无效查询，但“可能存在”必须回源验证；Redis 元数据异常不能按“必然不存在”处理。动态命名空间的本地段句柄缓存由 `peach.redis.bloom.local-cache-maximum-size` 限制（默认 `4096`），超过上限按最近最少使用淘汰；不缓存段目录，禁用 `enable-local-cache` 可关闭句柄缓存。
- **普通 Redis Template / Stream / Caffeine 多级缓存：** 请使用 [peach-redis](../peach-redis/README.md)。

### 最简 Maven 依赖（当前仓库）

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redission-distributedlock-starter</artifactId>
    <version>${revision}</version>
</dependency>
```

锁、防重、布隆和延迟队列 Starter 传递 `peach-redisson-starter`，无需手工引入 Jedis；用户自定义 `RedissonClient` 优先。旧混合 `peach-redis-common` 已删除，外部使用方必须升级依赖，仓库外 Maven 工程使用实际发布版本替换 `revision`。

**装配边界：** 仓库内这批业务启动入口使用 `@SpringBootApplication(scanBasePackages = "com.peach")`，不叠加 `@ComponentScan`，保留 Boot 自动配置扫描过滤器。Bloom 支持任意名称的自定义 `RedissonClient`；禁用默认客户端但继续使用锁能力时，必须提供替代客户端。扫描约定见仓库根 README。禁用默认客户端后如果仍要使用锁，必须自行提供 `RedissonClient`。

### 最简开发配置

```yaml
peach:
  redis:
    mode: standalone
    host: "${REDIS_HOST:127.0.0.1:6379}"
    password: "${REDIS_PASSWORD:}"
    database: 0
    redisson:
      enabled: true
```

Redisson-only 底座仍沿用 `peach.redis.*` 拓扑字段与 JsonJacksonCodec，不再依赖已删除的旧 `RedisConfig`。避免在日志输出凭据；TLS、Sentinel、Cluster 仍需在目标部署验证。

### 最小编程式锁示例

```java
@Service
@RequiredArgsConstructor
public class InventoryService {
    private final DistributedLockTemplate lockTemplate;

    public void updateStock(String sku, Runnable action) {
        lockTemplate.run("stock", sku, action);
    }
}
```

锁名称会按现有业务规则拼接，升级期间不能擅自更改 key 命名以免滚动发布时新旧实例锁域分裂。这个示例也不代表锁能替代数据库事务和最终一致性。

### 可靠性与数据迁移边界

| 情况 | 当前应如何理解 |
| --- | --- |
| Redis 断连/获取锁失败 | 必须阻止未受保护的关键操作继续执行，不自动降为 JVM 内本地锁 |
| 防重执行标记写入失败 | 抛出结果不确定异常；业务可能已成功，必须先查询数据库幂等记录并对账，不能盲目重试 |
| 延迟队列进程崩溃 | 当前 Lua 可靠队列具备租约回收及 fencing ACK；历史 Redisson 队列任务必须在切换前排空 |
| Bloom Filter 分段信息异常 | 不能依赖 negative 结果做不可逆业务决策，先通过权威数据源确认 |
| 更改锁名、codec 或消息格式 | 必须先验证存量数据/队列及跨版本滚动发布与回滚，不能仅以代码编译成功为准 |


## Redisson 依赖闭包收敛（Issue #43）

`peach-redission-common`、Bloom、DistributedLock 和 DelayQueue autoconfigure 以及各能力 Starter 均使用独立 Redisson 底座，不依赖已删除的 `peach-redis-common`。旧 `RedisConfig` 不再作为源码或 Maven 工件提供；回滚需事先准备可用的历史部署制品。

## 结构

**两层依赖模型：** 每个能力 Starter → `peach-redisson-starter` → `peach-redisson-autoconfigure` → RedissonClient。`peach-redission-common` 保留历史公共锁名 / 工具类，但不再承担独立客户端工厂的职责。


| 能力 | Autoconfigure | Starter | Quickstart |
| --- | --- | --- | --- |
| Distributed Lock | `peach-redission-distributedlock-autoconfigure` | `peach-redission-distributedlock-starter` | `peach-redission-quickstart` |
| Delay Queue | `peach-redission-delayqueue-autoconfigure` | `peach-redission-delayqueue-starter` | `peach-redission-quickstart` |
| Bloom Filter | `peach-redission-bloomfilter-autoconfigure` | `peach-redission-bloomfilter-starter` | `peach-redission-quickstart` |
| Repeat Guard | `peach-redission-repeat-autoconfigure` | `peach-redission-repeat-starter` | `peach-redission-quickstart` |

```mermaid
flowchart LR
    App[业务服务] --> Lock[Lock Starter]
    App --> Queue[DelayQueue Starter]
    App --> Bloom[BloomFilter Starter]
    App --> Repeat[Repeat Starter]
    Lock --> Redisson[(Redisson)]
    Queue --> Redisson
    Bloom --> Redisson
    Repeat --> Redisson
```

## 调用

可运行示例在 `peach-redission-quickstart`。生产只引入实际使用的 starter。

锁通过 `DistributedLockTemplate.call` 或 `@DistrbutedLock` 包住临界区。注解必须经过 Spring 代理，同类自调用不会生效。同一业务使用同一套锁名，不要混用公平锁和普通锁的不同名字。等待上限应小于上游预算。失败向上传播，不能改成无锁执行。模板负责释放锁。数据库唯一约束和状态判断仍然保留。

`@RepeatLimit` 只覆盖配置窗口内的进入和成功标记，不是数据库唯一约束。`requestId` 使用稳定业务身份。成功标记写失败时会抛出结果不确定异常，接到后先查业务状态，不能盲目重试。

延迟队列的发送方和 `ConsumerTask` 使用同一个 topic。消费者完成真实业务后才返回。`delayqueue-worker` 是受管执行组，推荐 `max-concurrency` 与 `peach.delay.queue.worker-count` 一致、`max-pending: 0`、`backpressure: REJECT`。缺失该组时启动失败。

Bloom 的“可能存在”只能作为回查前置过滤。`KeyNamingStrategy`、`CodecProvider` 和 `BloomScalePolicy` 通过 SPI 注册。切换命名或编码会改变存量数据含义，先做迁移。预热不是数据库迁移。

## 防重与锁生命周期修复

- `RedissionDataHandle#getDuration(long, TimeUnit)` 现保留 `NANOSECONDS`、`MICROSECONDS`、`MILLISECONDS` 等精度，不再错误按秒转换。
- `LocalCacheLock` 保留公共 `getLock(key, fair)` 入口，但实现改为固定 256 个公平锁条带，避免过期淘汰已锁定对象；不同 key 可能共享同一条带。
- `@RepeatLimit` 只以 Redisson 分布式锁作为跨实例互斥保障，不再依赖进程内锁预检查。业务执行成功后，如成功标记无法持久化，将明确抛出“业务已执行但防重状态未知”的异常，不再假装成功。**接到该异常不能盲目重试**，必须查询业务幂等记录/订单状态并对账。

## 边界

- 分布式锁只保护最小临界区，不替代数据库唯一约束、事务和状态校验。
- 延迟队列消费者必须处理重复、失败重试和业务幂等。
- 布隆过滤器“可能存在”需要回查权威数据源，不能直接用于授权、余额或唯一性最终判断。
- 防重复 key 必须来自稳定业务语义，不能替代真正的幂等设计。
- 历史 `redission` 拼写只做兼容，不作为新增模块命名模板扩散。

### 锁与防重注解生效范围

`@DistrbutedLock` 和 `@RepeatLimit` 现在同时支持方法级与类级声明，方法级优先覆盖类级，同一次代理调用只拦截一次。类级注解会对经 Spring AOP 代理的公开业务方法生效，升级前应排查存量类级声明，避免意外增加互斥或防重范围；类内自调用仍不会经过代理。`DistributedLocker#getLock` 只返回锁对象，不会自动加锁，调用方须显式执行 `lock` / `tryLock`；锁等待遭中断时返回 `false`，并保留当前线程的中断标志。

## 按机构保护业务资源

同一资源的读写入口使用相同的名称和参数顺序。例如在 Spring 代理方法上使用 `@DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true, lockType = LockType.READ, waitTime = 2)`。修改配置时切换到 `WRITE`。默认时间单位为秒。启用 `scoped` 后从审计上下文获取机构，按顺序对各参数进行长度编码和摘要计算。后台任务用可信记录的机构和资源 ID 调用 `LockScope.resource(orgId, id)`，将结果作为模板的单个资源键。默认关闭此选项，保留旧键。

`@RepeatLimit` 的 `durationTime = 0` 只防并发。正值表示成功后的秒数。启用机构范围时，正常完成的 void 方法计入成功，有返回值的方法遇到 null 或失败的 Peach Response 不写标记。已有事务时等提交后写标记，在事务完成后释放锁。锁等待失败时拒绝执行，数据库更新仍需复查状态。

通过 `peach.lock.wait` 查看锁等待时间，按锁类型与结果区分获取成功、竞争、中断和异常。指标不包含机构、用户或资源键。

装配分布式锁时，容器中已注册的方法校验处理器会将约束检查放在已有切面之前，避免非法参数访问 Redis。交互式创建及手动触发使用 `RepeatLimit.INTERACTIVE_SECONDS` 拦截成功后两秒内的重复提交。
