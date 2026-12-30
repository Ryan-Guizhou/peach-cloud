# peach-redis

[English](README.en-US.md) | 中文

`peach-redis` 通过独立 `peach-redis-starter` 提供 Jedis / Spring Data Redis 连接底座，Tool、多级缓存和 Stream 按能力选择 Starter。旧混合客户端模块 `peach-redis-common` 已从仓库源码、Maven reactor 和 BOM 删除，不再作为可构建的兼容工件；原使用方必须迁移 Starter，不能继续依赖旧坐标。

## 组件定位与版本

**装配边界：** 业务通过能力 Starter 获取 Jedis 底座，Tool/Stream 不声明未使用的 Redisson 依赖；MultiCache 的 autoconfigure 只引用 Tool 契约，运行依赖由 Starter 聚合。启动入口保留 Boot 默认扫描过滤器，避免条件 Bean 提前评估。扫描约定见仓库根 README。

**面向谁：** 需要 Redis 数据结构操作、应用级 L1 + Redis L2 缓存或 Redis Stream 消息能力的 Spring Boot 业务服务。这里的 `peach-redis` 是 Maven 聚合模块，不是将全部能力打包的单个依赖。按需要选用对应 Starter，避免将 Stream、缓存和通用 DAO 一并接入。

**当前基线：** Java 21 / Spring Boot 3.5.4。独立 Redis 底座使用 Jedis，独立 Redisson 使用 `peach-redisson-starter`；不再发布旧 `peach-redis-common`。历史序列化配置已作为测试夹具保留，不等于旧发行版二进制滚动兼容验收。以下矩阵反映当前源码能力，项目收尾见 [Issue #18](https://github.com/Ryan-Guizhou/peach-cloud/issues/18)。

仓库内的 Redis 7.2 测试覆盖独立客户端、Tool、MultiCache 和 Stream。尚未覆盖的是真实旧发行版 SaSession、混合发布、目标环境的 Nacos/ACL/TLS 轮换，以及业务故障注入。连通性测试不能代替这些验收。

**MultiCache L1 竞争边界：** 收到 Pub/Sub 失效通知后会推进本地失效版本号；在途 Redis GET/PTTL 只在版本未变化时回填 Caffeine，避免通知到达后被旧读取重新污染 L1。Redis Pub/Sub 仍是最终一致的失效通道，网络中断期间依赖重新订阅时全量清空 L1，不能替代业务数据版本或数据库事务。

**异步缓存清理：** `MultiCacheManagerService.asyncClear(cacheName)` 只向 `peach-virtual-thread` 已注册的 `multicache-clear` 业务组提交任务，不再创建独立平台线程。接入多级缓存 Starter 时需配置：

```yaml
peach:
  virtual-thread:
    groups:
      multicache-clear:
        max-concurrency: 4
        max-pending: 16
        backpressure: REJECT
```

未配置业务组时 `asyncClear` 会明确拒绝；组满或关闭时遵守现有虚拟线程背压策略。清理操作异常由虚拟线程异常处理器记录，涉及强一致性时请使用同步 `clear` 等待结果。

**动态缓存数量上限：** `peach.multicache.max-cache-instances` 默认为 `256`，限定一个 `MultiCacheManager` 可创建的 Caffeine/L1 缓存实例总数；新缓存名超过上限会显式报错，而不是无限占用堆内存。已创建的动态缓存也计入 `getCacheNames()`，可被 `clearAll()` 遍历。请不要直接使用无限变化的用户输入作为缓存名称；缓存 Key 应放在固定缓存名之下。

**Redis DAO 失败语义：** 键管理、写入、发布、列表删除和计数器操作不会将 Redis 故障或未知确认静默解释为成功。`expire(key, Duration)` 对不存在的键返回 `false`；条件写入的 `false` 表示条件不满足。批量删除失败时可能已有部分键被删除，不能视为整体回滚；Pub/Sub 发布给 0 个订阅者属于正常结果。调用方仍需处理故障与业务幂等。

## ACL、Sentinel 与 Cluster 配置契约（Issue #49）

独立 `peach-redis-starter` 同时支持数据节点 ACL 和独立 Sentinel ACL；两类认证信息不应混用。下列键在未配置时保持兼容默认值：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `peach.redis.username` | 空 | Redis 数据节点用户名，Standalone / Sentinel / Cluster 均适用 |
| `peach.redis.password` | 空 | Redis 数据节点密码 |
| `peach.redis.sentinel-username` | 空 | Sentinel 自身的 ACL 用户名，可与数据节点不同 |
| `peach.redis.sentinel-password` | 空 | Sentinel 自身的密码 |
| `peach.redis.ssl-enabled` | `false` | Jedis SSL/TLS 开关；与 Redisson 的 `ssl-enable` 独立 |
| `peach.redis.jedis.max-total` | `128` | Jedis 连接池最大连接数 |

Redis Cluster 只支持数据库 `0`，非法值启动时直接失败。两份 Nacos 模板使用相同配置键；密码应在安全配置源维护，不能提交真实凭据。应用自定义 `RedisConnectionFactory` 仍优先于默认 Jedis 工厂。具体多拓扑执行方式见下方 Issue #47 验收章节。

## 完整能力矩阵

| 模块 / Starter | 核心入口 | 能做什么 | 典型场景 | 当前限制 / 注意事项 |
| --- | --- | --- | --- | --- |
| 连接底座 / `peach-redis-starter`（推荐） | `RedisConnectionFactory`、`RedisTemplate`、`StringRedisTemplate` | 独立 Jedis、Standalone/Sentinel/Cluster、TLS、ACL、连接池、自定义工厂退让 | Sa-Token / Tool / 缓存 / Stream | 不创建 `RedissonClient`；Cluster 仅数据库 0；保留旧序列化格式，旧会话滚动兼容待验证 |
| `peach-redis-tool-starter` | `RedisDao` | String、TTL、Hash、List、Set、ZSet、Pub/Sub 和批量删除 | 会话辅助数据、计数、业务 KV、标签 | `scan()` 支持单机/Cluster；默认最多返回 10,000 个唯一 key、最长 10 秒，超限抛异常；`count` 仅为批次提示，跨槽删除逐键执行 |
| `peach-redis-multicache-starter` | `MultiCacheManager`、`MultiCacheManagerService`、Spring Cache | Caffeine L1 + Redis L2、TTL 抖动、CacheManager/注解接入、Pub/Sub 失效广播 | 商品详情、相对稳定的配置/字典缓存 | Pub/Sub 是尽力失效而非强一致；`clear()` 使用有界模式删除；扫描超限直接失败并清理本地 L1，不能承诺 Redis L2 已全部删除；跨实例无强一致保证 |
| `peach-redis-stream-starter` | `RedisStreamPushHandler`、`RedisStreamHandler`、`MessageConsumer` | Stream 生产、group/broadcast 消费、消费者回调 | 轻量业务消息、事件处理 | 消费组仅在业务成功后显式 ACK；失败保留 PEL；可选定时认领、指数退避及 DLQ（默认关闭，仍需故障注入） |

停止 Stream 监听器后，默认线程池最多等待 7 秒，让阻塞读取返回。超时会记录告警，正在处理的业务消息不会被强制中断。自定义同名线程池的关闭策略由提供方负责。

### 如何选择

- 业务统一注入 `RedisDao`。文本和对象均使用 `vGet`、`vSet`、`hmGet`、`hmSet` 和 `convertAndSend`，由模板统一序列化。发布成功不代表订阅者已处理消息。
- 权限集合、用户资料哈希和设置快照的 Lua 写入使用模板的值或哈希序列化器。计数、超时和版本参数使用 UTF-8 文本。从旧版明文缓存升级时，先更新网关，再发布设置快照。旧用户资料无法解码时需要重新登录。
- 共享脚本放在 [lua 资源目录](peach-redis-tool-autoconfigure/src/main/resources/lua/)，在 `RedisDao` 声明脚本和返回类型，调用 `execute` 时分别传入键列表和文本参数。多键脚本要求同槽。网关、Stream、Redisson 和多级缓存保留各自的客户端适配。
- `RedisDao.replaceSet` 和 `replaceHash` 使用单键脚本整体替换文本集合或哈希，空内容删除键，替换后不保留旧 TTL。跨键操作不保证原子性。
- **批量查找与清理：** `RedisDao#scan` 默认最多收集 10,000 个唯一键且最多执行 10 秒；超限明确报错、不返回截断结果。`deletePattern` 拒绝 `*` 等无业务前缀的通配模式，全部扫描成功才分批删除。`COUNT` 仍只是 Redis 遍历提示，操作不是一致快照；大键空间需按业务 namespace 拆分处理。
- **仅缓存键值、结构化数据：** 使用 Tool。原生 `RedisTemplate` 可直接满足的场景无需再次封装 DAO。
- **Caffeine L1 选项：** 默认强引用，显式 `WEAK` 会改变缓存键的引用匹配行为；`putIfAbsent` 使用 Redis 原子 SET NX，而跨节点失效仍依赖尽力而为的 Pub/Sub。
- **需要本地缓存加速：** 使用 MultiCache，并接受短暂陈旧、设置合理 TTL；安全相关实时授权不要仅依赖本地缓存。
- **需要消息消费：** 使用 Stream；当前版本应自行保证业务幂等及失败恢复，不能视为可靠投递的完整替代方案。
- **需要锁、布隆过滤器、延迟队列、防重复：** 转到 [peach-redission](../peach-redission/README.md)，不要把该能力误归入 Redis Tool。
- **Gateway：** 使用独立响应式 Lettuce；不要通过 Redis Tool 为 WebFlux 事件循环引入阻塞调用。

### 集合扫描与缓存清理兼容说明（Issue #97）

- 集合扫描统一使用 `RedisDao#hmScan/sScan/zScan(key, count)`，第一个参数是实际 Hash/Set/ZSet 键，`count` 只是游标提示；结果类型明确并受数量和时间预算保护。已删除且不保留兼容包装的入口：`keys` 改为 `scan`；`hscan` / `sscan` / `zscan` 改为 `hmScan` / `sScan` / `zScan`；秒数版 `expire` 和 `vSetUpdate` 改为 `expire(key, Duration)`；`hmDel` / `hmSetIncrement` 改为 `hmDelete` / `hmIncrement`；`lLeftIndexFirst` / `lRightIndexFirst` 改为 `lindex(key, 0)` / `lindex(key, -1)`；无界 `lRange(key)`、单参数 `lRemove` 和 `delete(String[])` 改为带范围或 `Set` 的重载；`rangeByScore` 改为 `zRangeByScore`。秒数版 `vSet` 仍保留。`expire(key, Duration)` 对不存在的键返回 `false`。这次删除不迁移 Redis 存量数据。
- `MultiCache.clear()` 通过构造器注入的 `RedisDao` 执行有界命名空间删除，不再依赖全局 Hutool `SpringUtil`；扫描失败仍清理本地 L1，不能视为远端 L2 成功删除。
- TTL 更新统一使用 `expire(key, Duration)`，键不存在返回 `false`；秒数版 `vSet` 保留，写入值与 TTL 仍原子执行。

### Redis Tool 有界扫描配置

```yaml
peach:
  redis:
    tool:
      scan:
        max-results: 10000
        timeout-millis: 10000
```

这些限制默认生效，分别允许 1–100000 个唯一 key、1–60000 毫秒。`scan(matchKey, count)` 和 `deletePattern(pattern, count)` 保留，重复的 `keys` 别名已删除。超过上限会失败，不静默截断结果；`MultiCache.clear()` 在二级删除失败时仍清空本实例 L1，但不会声称其他节点 L2 已清空。

### 最简依赖（当前版本）

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redis-tool-starter</artifactId>
    <version>${revision}</version>
</dependency>
```

`revision` 来自本仓库 Maven reactor；仓库外使用已发布的实际版本。Tool / MultiCache / Stream Starter 传递 `peach-redis-starter`，旧 `peach-redis-common` 不再构建；对旧环境升级仍需核对 Nacos 配置、Session 与存量 Redis 数据。

### 最简配置（当前项目约定）

```yaml
peach:
  redis:
    mode: standalone
    host: "${REDIS_HOST:127.0.0.1:6379}"
    password: "${REDIS_PASSWORD:}"
    database: 0
```

此示例使用开发环境占位信息；生产环境凭据应来自安全配置源。当前拓扑字段是 `peach.redis.*` 而非 `spring.data.redis.*`。多级缓存需额外配置 `peach.multicache.*`，Stream 的启用项是 **`peach.redis.stream.enable`**（不是 `enabled`）。

### 代码示例（Tool）

```java
@Service
@RequiredArgsConstructor
public class ProfileCacheService {
    private final RedisDao redisDao;

    public void cache(String userId, String value) {
        redisDao.vSet("profile:" + userId, value, java.time.Duration.ofMinutes(5));
    }

    public Object find(String userId) {
        return redisDao.vGet("profile:" + userId);
    }
}
```

以上通过已有 `RedisDao` API 演示。建议生产中统一 key 命名、TTL 和故障策略，且避免在 key 或日志中写入个人敏感信息。

### 故障与兼容约定

| 情况 | 处理原则 |
| --- | --- |
| Redis 不可达 | 缓存可按业务回源；凭证、鉴权、验证码等关键路径不应放行 |
| 多级缓存失效订阅掉线 | 本地值可能陈旧，限制 L1 TTL，重连清理和跨实例一致性仍待完善 |
| Stream 处理异常 | group 模式失败消息留在 PEL；可选的 XPENDING/XCLAIM 定时恢复、退避及 DLQ 默认关闭，启用前必须完成业务持久幂等和故障注入验收 |
| 更换 Jackson/客户端 | 先验证旧 Redis JSON 与存量 key 可读，不可直接变更会话协议 |


## 业务依赖迁移进展（Issue #41）

- **Sa-Token**：autoconfigure 通过 `RedisConnectionFactory` 接入，Starter 传递 `peach-redis-starter`；旧混合工件已删除，现有 Sa-Token JSON/key 约定保持不变。
- **Captcha**：autoconfigure 只声明可选的 Spring Data Redis、Hutool 编译依赖，内存缓存实现仍可独立使用。
- **Auth / Setting / Message**：业务模块改为独立 Redis Starter；Auth 启动模块移除能由 Starter 传递的旧 Jedis、Redisson 和 Spring Data Redis 直连依赖。
- **目标环境验收**：存量 Redis key、真实旧发行版 Session 登录/退出、网关 Lettuce 隔离、Nacos 配置和 Sentinel/Cluster/TLS 发布需在目标环境复核；移除 Maven 模块本身不代表这些生产操作已执行。

## 旧客户端依赖收敛（Issue #43）

Redis Tool / MultiCache / Stream 的 autoconfigure 与 Quickstart POM 不再依赖旧 `peach-redis-common`；本轮连同 BOM、reactor 和遗留 `RedisConfig` 源码一起删除。`RedisDaoImpl` 使用模块内 Cluster 常量，Redisson 能力也不依赖旧模块。真实 Redis 7.2 基础验证不能替代生产环境的跨版本数据及会话滚动验收。

## 结构

| 能力 | Autoconfigure | Starter | Quickstart |
| --- | --- | --- | --- |
| Tool | `peach-redis-tool-autoconfigure` | `peach-redis-tool-starter` | `peach-redis-quickstart` |
| MultiCache | `peach-redis-multicache-autoconfigure` | `peach-redis-multicache-starter` | `peach-redis-quickstart` |
| Stream | `peach-redis-stream-autoconfigure` | `peach-redis-stream-starter` | `peach-redis-quickstart` |

```mermaid
flowchart LR
    App[业务服务] --> Tool[Tool Starter]
    App --> Cache[MultiCache Starter]
    App --> Stream[Stream Starter]
    Tool --> Redis[(Redis)]
    Cache --> Redis
    Stream --> Redis
```

## 选择

- 通用 Redis 访问：`peach-redis-tool-starter`。
- 本地 + Redis 多级缓存：`peach-redis-multicache-starter`。
- Redis Stream 消费/生产：`peach-redis-stream-starter`。

## 示例

可运行示例在 `peach-redis-quickstart`。`peach.redis` 配客户端，`peach.multicache` 配应用缓存。Tool、MultiCache 和 Stream 分属各自 starter，聚合示例不是生产依赖。`vSetIfAbsent` 返回 false 表示条件未满足，不是 Redis 故障。带 TTL 的条件写入使用支持 TTL 的入口，不要把 SETNX 和 EXPIRE 拆成两条命令。缓存名使用有限业务域，不要用任意用户输入创建无限缓存实例。Stream 在业务成功后 XACK，失败留在 PEL。

### Pending 恢复与 DLQ

Consumer Group 恢复为可选的至少一次处理；现有恢复测试需要显式准备 Redis，不以本文宣称 CI 已执行。

- **默认关闭**：设置 `peach.redis.stream.recovery.enabled=true` 开启；仅适用于 Consumer Group。启用之前必须让业务消费者按消息 ID 或业务主键实现持久幂等。广播模式不支持恢复。
- **恢复算法**：单线程定时以 `XPENDING` 分页读取，每次不超过 `batch-size`，然后以 `XCLAIM` 认领超过动态空闲阈值的记录；重试间隔按投递次数指数递增（`min-idle` 到 `max-retry-delay`）。业务处理成功后 XACK。
- **死信路径**：当投递次数达到 `max-attempts`，把原 RecordId、来源、投递次数与载荷写入独立 DLQ Stream；写入确认后才 XACK 源记录。默认 DLQ 名为 `源流名:dlq`。DLQ 与源流非跨键原子提交，崩溃时可能重复写死信，必须按 `sourceId` 去重。
- **运维重放、统计与对账（Issue #87 / #93）**：可注入 `RedisStreamPendingRecovery` 使用 `backlog()` 获取 PEL/DLQ 数量，调用 `replayDeadLetter(dlqRecordId)` 将原 Stream 仍存在的消息字段重发为新 RecordId。先核对 DLQ 的 `sourceStream/sourceGroup/sourceId`。新死信在现有字段之外额外保存 `originalField:` 编码的原始业务字段，源记录被裁剪后仍可恢复；历史死信仍需从源 Stream 精确读取，已裁剪则拒绝。原死信保留供审计。重复手动执行可能重复发布，必须有业务持久幂等。
- **跨键 DLQ/XACK 故障窗口（Issue #93）**：调用 `deadLetterTransferState(dlqRecordId)` 会校验死信来源 Stream/Group/ID，仅按精确 ID 读取并返回源 ID、是否仍在 PEL、源记录是否存在；**不会**确认、删除、重放或推断业务是否完成。人工处理前须暂停同组所有实例消费与恢复，并根据业务真值对账。
- **验收边界**：仍为至少一次，故障注入、Redis 主从切换/Cluster、告警接入尚需目标环境验收；不可宣称 exactly-once 或强一致恢复。客户端重启不会清空 PEL。

```yaml
peach:
  redis:
    stream:
      enable: true
      consumer-type: group
      recovery:
        enabled: true
        batch-size: 32
        max-attempts: 5
        min-idle: 60s
        max-retry-delay: 15m
        interval: 30s
        # dead-letter-stream: order-status:dlq
```


**确认与恢复边界**：Consumer Group 使用手动 XACK：业务回调成功才确认，失败保留 PEL。每个服务实例的消费者名称带随机后缀；线程池由 Spring 管理。可选 `XPENDING`/`XCLAIM` 自动认领、退避与 DLQ 已实现但默认关闭；跨键 DLQ 写入与源流 XACK 非原子操作，处理关键事件必须独立持久化幂等。

## Redis-only 底座（新增）

本仓库提供 `peach-redis-autoconfigure`、`peach-redis-starter`、`peach-redis-quickstart`；独立 Jedis 底座不创建 `RedissonClient`，Tool / MultiCache / Stream 能力通过各自 Starter 接入。旧 `peach-redis-common` 已删除，旧业务须明确迁移到相应 Starter，不得依赖原聚合 jar。

| 能力 | 接入入口 | 重要约束 |
| --- | --- | --- |
| Redis-only / `peach-redis-starter` | `RedisConnectionFactory` / `RedisTemplate` / `StringRedisTemplate` | 默认 Jedis；已有用户工厂优先；JSON value 使用旧 Jackson2JsonRedisSerializer 协议 |
| Tool / `peach-redis-tool-starter` | `RedisDao` | 独立依赖新底座，SCAN 大键空间需低频执行 |
| MultiCache / `peach-redis-multicache-starter` | `MultiCacheManagerService` | 额外依赖 Tool、Caffeine 与 Hutool，缓存同步为尽力而为 |
| Stream / `peach-redis-stream-starter` | `RedisStreamHandler` | 使用通用 `RedisConnectionFactory`；业务成功后 ACK、失败保留 PEL；可选 Pending 认领、退避与 DLQ 默认关闭 |

**最小依赖**（项目父 POM 管理版本）：

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redis-starter</artifactId>
    <version>${revision}</version>
</dependency>
```

**最小配置**：沿用 `peach.redis.mode / host / password / database`；可通过 `peach.redis.enabled=false` 关闭新自动装配、`peach.redis.ssl-enabled=true` 开启 TLS、`peach.redis.jedis.max-total` 调整连接预算。已有 `RedisConnectionFactory` 优先，默认池 `max-total=128`。

**最短路径**：仓库根目录运行 `mvn -pl peach-middleware/peach-redis/peach-redis-quickstart -am spring-boot:run`；需 Docker 的真实集成测试执行对应 Maven test 并显式开启相关集成测试。Quickstart 不需要 Redisson；Sa-Token、Auth/Setting/Message 已接入独立底座。旧 `RedisConfig` 不再提供，真实旧发行版会话仍须单独做生产滚动验证。

## 一致性

- Pub/Sub 失效广播只携带缓存名和发送者，远端按整个 cacheName 清空 L1，不按单个业务 key 失效。
- 首次订阅和重新订阅确认时，只清除当前 JVM 已创建缓存的 Caffeine L1。Pub/Sub 不能重放断线期间的通知。
- 回填 L1 时读取 Redis PTTL，并在本地保存有界截止时间。纯 L1 命中不再访问 Redis。剩余寿命已结束、本地截止时间丢失或 PTTL 无法确认时不使用这份本地值。PTTL 为 -1 的键仍按 Caffeine 自己的过期策略。
- 普通构建不会启动 Sentinel、Cluster、TLS 或 ACL。这些拓扑、长连接原位重连和真实旧会话滚动兼容都要在目标环境单独验收。
- 网关继续使用自己的响应式 Lettuce，不经过这些 Starter。Sa-Token 的有界 SCAN 见 `peach-satoken` README。

## 边界

- key 必须有稳定命名空间和必要隔离维度，敏感值不直接进入 key 或日志。
- 缓存必须明确 TTL、失效、回源和一致性策略。鉴权和支付不能只靠 L1。
- Stream 消费必须业务幂等，并明确 ACK、重试、积压和失败治理。
- Pub/Sub、Stream 和缓存都不是强一致或 Exactly-Once。

## 合并并发回源

在缓存未命中的分支复用同一个 `ConcurrentCacheLoads` 实例，调用 `loads.load(key, loader)`。键须覆盖权限范围、数据类型、版本和查询条件。仅同进程、同键且时间重叠的调用共享结果，等待超过两秒后独立加载。异常会传给等待方，结束后移除占位。事务内直接回源。可变结果由调用方复制。通过 `peach.cache.load` 的 `shared` 和 `timeout` 结果观察合并与超时。
