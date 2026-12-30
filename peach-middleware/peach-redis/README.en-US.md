# peach-redis

English | [中文](README.md)

`peach-redis` provides an independent Jedis / Spring Data Redis foundation with `peach-redis-starter`, plus Tool, MultiCache and Stream feature Starters. The obsolete mixed-client `peach-redis-common` module has been deleted from source, Maven reactor and BOM; it is no longer built as a compatibility artifact. Downstream consumers must migrate to the appropriate Starters.

## Purpose and compatibility

**Assembly boundary:** feature Starters supply the Jedis foundation; Tool/Stream do not declare unused Redisson dependencies. MultiCache autoconfigure references the Tool contracts, while its Starter assembles runtime dependencies. Application entry points retain Boot's default scan filters to avoid evaluating conditional beans too early. Scan rules are in the repository root README.

**Audience:** Spring Boot services needing Redis data structures, Caffeine L1 + Redis L2 caching, or Redis Stream messages. `peach-redis` is a Maven aggregator, **not** one dependency that enables every feature. Select only the needed starter.

**Current baseline:** Java 21 / Spring Boot 3.5.4. Redis uses the standalone Jedis foundation; Redisson uses `peach-redisson-starter`. The old `peach-redis-common` is no longer provided. Historical serializer configuration remains as a test fixture, which does **not** establish old released-binary rolling compatibility. The matrix reflects the current sources; see [Issue #18](https://github.com/Ryan-Guizhou/peach-cloud/issues/18).

In-repository Redis 7.2 tests cover the independent client, Tool, MultiCache and Stream. A released old SaSession fixture, mixed-binary rollout, target-environment Nacos/ACL/TLS rotation and business fault injection are still unverified. Connectivity tests do not replace that acceptance.

## ACL, Sentinel and Cluster configuration (Issue #49)

The independent `peach-redis-starter` supports separate credentials for data nodes and Sentinel itself. Do not conflate them. Unset values preserve legacy defaults:

| Property | Default | Meaning |
| --- | --- | --- |
| `peach.redis.username` | blank | Data-node ACL username in standalone, Sentinel and Cluster modes |
| `peach.redis.password` | blank | Data-node password |
| `peach.redis.sentinel-username` | blank | Optional separate Sentinel ACL username |
| `peach.redis.sentinel-password` | blank | Optional separate Sentinel password |
| `peach.redis.ssl-enabled` | `false` | Jedis SSL/TLS flag, independent of Redisson's `ssl-enable` |
| `peach.redis.jedis.max-total` | `128` | Maximum Jedis pool connections |

Redis Cluster requires database `0`; invalid values fail during startup. Both Nacos templates use the same property keys. Put real passwords in a secure configuration source, never the repository. User-provided `RedisConnectionFactory` still wins over the default Jedis factory. See the Issue #47 section below for real topology verification.

**MultiCache L1 invalidation race:** each Pub/Sub invalidation advances a local revision; in-flight Redis GET/PTTL results populate Caffeine only if the revision is unchanged. On a detected race, reads re-fetch L2 instead of returning the invalidated value. Pub/Sub remains an eventually consistent invalidation channel and does not replace domain version checks or database transactions.

**Managed async cache clear:** `MultiCacheManagerService.asyncClear(cacheName)` submits exclusively to the `peach-virtual-thread` static group `multicache-clear` rather than creating unmanaged threads. Configure `peach.virtual-thread.groups.multicache-clear` with bounded `max-concurrency`, `max-pending`, and `backpressure: REJECT`. Without this group the method fails explicitly; rejection on capacity/shutdown is propagated to the caller. Use synchronous `clear` if the caller must observe completion.

**Dynamic cache instance cap:** `peach.multicache.max-cache-instances` defaults to `256` and limits the number of named Caffeine/L1 caches created per manager. A new name beyond the limit fails explicitly instead of retaining unbounded cache objects. `getCacheNames()` now includes instantiated dynamic names, so `clearAll()` can clear them. Keep cache names stable and put user-specific values in cache keys.

**Redis DAO failure semantics:** Key management, writes, publishing, list removal and counters do not hide Redis failures or missing confirmations as success. `expire(key, Duration)` returns false for missing keys; conditional writes return false when their conditions fail. Batch deletion failures may leave partially deleted data, not a rollback. Publishing to zero subscribers is valid. Callers must still handle failures and business idempotency.

## Complete capability matrix

| Module / starter | Main API | Capabilities | Use cases | Current limitation |
| --- | --- | --- | --- | --- |
| Foundation / `peach-redis-starter` (recommended) | `RedisConnectionFactory`, `RedisTemplate`, `StringRedisTemplate` | Independent Jedis, standalone/Sentinel/Cluster, TLS, ACL, pooling, custom-factory backoff | Sa-Token / Tool / cache / Stream | No `RedissonClient`; Cluster DB must be 0; stored format retained, rolling session compatibility still pending |
| `peach-redis-tool-starter` | `RedisDao` | String, TTL, Hash, List, Set, ZSet, Pub/Sub and batch deletion | KV, counters, tags, session support | `scan()` supports standalone and all Cluster masters; 10,000 unique keys / 10s by default, throws on overflow; `count` remains a cursor hint; cross-slot deletion stays per-key |
| `peach-redis-multicache-starter` | `MultiCacheManager`, `MultiCacheManagerService`, Spring Cache | Caffeine L1 and Redis L2; TTL jitter; manual and annotation APIs; Pub/Sub invalidation | Product detail, configuration and dictionary caching | Best-effort invalidation, not strong consistency; `clear()` uses bounded deletion; over-limit scans throw and still evict local L1, but Redis L2 may remain; no cross-node strong consistency |
| `peach-redis-stream-starter` | `RedisStreamPushHandler`, `RedisStreamHandler`, `MessageConsumer` | Produce Stream records, group/broadcast consumption, consumer callbacks | Lightweight event messages | Group consumers ACK only on success and retain failures in PEL; opt-in scheduled reclaim, backoff and DLQ are implemented but disabled by default and require fault-injection acceptance |

After the Stream listener stops, the default executor waits up to seven seconds for pending reads to return. A timeout logs a warning without interrupting business handlers. Applications providing their own executor under the same name manage its shutdown policy.

### Which module should I use?

- Inject `RedisDao` for application access. Use `vGet`, `vSet`, `hmGet`, `hmSet` and `convertAndSend` for strings and objects. The template handles serialization. Publication does not confirm subscriber processing.
- Lua writes permission sets, user profiles and settings snapshots with the template value or hash serializers. Counter, expiration and version arguments use UTF-8 text. When upgrading from raw text caches, update the gateway first and republish the settings snapshots. Users with incompatible cached profiles must sign in again.
- Store shared scripts in the [Lua resource directory](peach-redis-tool-autoconfigure/src/main/resources/lua/). Declare each script and its result type in `RedisDao`, then pass the key list and text arguments separately to `execute`. Multiple keys must share a cluster slot. The gateway, Streams, Redisson and multi-level cache retain their client adapters.
- `RedisDao.replaceSet` and `replaceHash` replace a text set or hash in a single-key script. Empty inputs delete the key. Replacement discards the old TTL. Changes across keys are not atomic.
- **Key enumeration and cleanup:** `RedisDao#scan` returns at most 10,000 unique keys within a 10-second traversal by default; exceeding either bound throws without returning partial results. `deletePattern` rejects unscoped wildcard patterns such as `*` and deletes only after a complete bounded scan. `COUNT` remains a cursor hint; large keyspaces need separate business namespaces.
- **Redis structures:** Tool, or Spring `RedisTemplate` directly if no wrapper is needed.
- **Caffeine L1 behavior:** Strong references are now the default; explicit `WEAK` changes key reference semantics. `putIfAbsent` uses Redis atomic SET NX; cross-node invalidation still uses best-effort Pub/Sub.
- **Local cache acceleration:** MultiCache, with explicit TTL and tolerance for temporary staleness; never rely solely on L1 for real-time authorization.
- **Stream messaging:** Stream; current implementation requires application idempotency and separate recovery arrangements.
- **Distributed locks / bloom filters / delay queues / duplicate suppression:** use [peach-redission](../peach-redission/README.en-US.md), not the Redis Tool.
- **Gateway:** retain the standalone reactive Lettuce setup; avoid blocking Redis calls on WebFlux event-loop threads.

### Collection scans and cache-clear compatibility (Issue #97)

- Collection scans use typed `RedisDao#hmScan/sScan/zScan(key, count)`. The first argument is the actual Hash/Set/ZSet key, COUNT is only a cursor hint, and result/time budgets apply. Removed APIs have no compatibility wrappers: `keys` becomes `scan`; `hscan` / `sscan` / `zscan` become `hmScan` / `sScan` / `zScan`; seconds-based `expire` and `vSetUpdate` become `expire(key, Duration)`; `hmDel` / `hmSetIncrement` become `hmDelete` / `hmIncrement`; `lLeftIndexFirst` / `lRightIndexFirst` become `lindex(key, 0)` / `lindex(key, -1)`; unbounded `lRange(key)`, single-argument `lRemove` and `delete(String[])` become the ranged or `Set` overloads; `rangeByScore` becomes `zRangeByScore`. The seconds-based `vSet` remains. `expire(key, Duration)` returns false when the key is missing. This removal does not migrate stored Redis data.
- `MultiCache.clear()` uses an injected `RedisDao`, not a global Hutool `SpringUtil` lookup; it retains bounded namespace deletion and evicts local L1 even when the remote L2 delete fails.
- Update TTL with `expire(key, Duration)`, which returns false for a missing key. The seconds-based `vSet` remains and still atomically writes value and TTL.

### Bounded Redis Tool SCAN configuration

```yaml
peach:
  redis:
    tool:
      scan:
        max-results: 10000
        timeout-millis: 10000
```

Defaults apply without additional properties; valid ranges are 1–100000 unique keys and 1–60000 milliseconds. `scan(matchKey, count)` and `deletePattern(pattern, count)` remain; the duplicate `keys` alias was removed. Limits fail explicitly, not via truncated results. `MultiCache.clear()` evicts its local L1 even if the L2 scan fails; this does not imply all remote Redis values were deleted.

### Minimal Maven dependency (current release)

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redis-tool-starter</artifactId>
    <version>${revision}</version>
</dependency>
```

`revision` resolves within this Maven reactor; use the actual published version externally. Tool / MultiCache / Stream Starters transitively include `peach-redis-starter`; the old `peach-redis-common` is no longer built. Deployment still requires target Nacos, session and persisted-data checks.

### Minimal configuration (current project convention)

```yaml
peach:
  redis:
    mode: standalone
    host: "${REDIS_HOST:127.0.0.1:6379}"
    password: "${REDIS_PASSWORD:}"
    database: 0
```

Development placeholders only; use a secure secret source in production. Current topology config uses `peach.redis.*`, not `spring.data.redis.*`. MultiCache uses `peach.multicache.*`, and Stream is enabled using **`peach.redis.stream.enable`**, not `enabled`.

### Tool usage example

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

Uses the existing `RedisDao` API. Production code should standardize key naming, TTL and failure rules and avoid personal data in keys or logs.

### Failure and compatibility policy

| Situation | Recommendation |
| --- | --- |
| Redis unavailable | Ordinary caches may fall back to source; authentication, tokens and CAPTCHA must not be bypassed |
| Multicache subscription disconnected | Local data can become stale; bound L1 TTL; reconnect invalidation and cross-node consistency still need improvement |
| Stream handler fails | Group-mode failures stay pending; optional XPENDING/XCLAIM recovery, backoff and DLQ are disabled by default. Durable business idempotency and failure-injection acceptance remain required |
| Changing Jackson or client driver | Test persisted JSON and existing keys first; do not silently change stored session format |


## Application dependency migration progress (Issue #41)

- **Sa-Token:** its autoconfiguration consumes `RedisConnectionFactory`, and the Starter transitively supplies `peach-redis-starter`. The retired mixed artifact is deleted; existing Sa-Token JSON/key formats are unchanged.
- **Captcha:** its autoconfiguration declares optional Spring Data Redis and Hutool compile dependencies; in-memory captcha storage remains usable independently.
- **Auth / Setting / Message:** service modules use the independent Redis Starter. The Auth launcher removes redundant direct Jedis, Redisson and Spring Data Redis dependencies provided by the Starters.
- **Target-environment acceptance:** persisted keys, genuine old-release sessions and login/logout, Gateway Lettuce isolation, Nacos profiles and Sentinel/Cluster/TLS rollout must be checked in the target deployment; deleting the Maven module is not evidence that this happened.

## Legacy client dependency cleanup (Issue #43)

Redis Tool / MultiCache / Stream autoconfigure and Quickstart POMs no longer declare old `peach-redis-common`; its BOM, reactor entry and legacy `RedisConfig` source are now removed. `RedisDaoImpl` uses a local Cluster mode constant and Redisson features depend on the independent client. Real Redis 7.2 tests do not establish mixed-binary production compatibility.

## Structure

| Capability | Autoconfigure | Starter | Quickstart |
| --- | --- | --- | --- |
| Tool | `peach-redis-tool-autoconfigure` | `peach-redis-tool-starter` | `peach-redis-quickstart` |
| MultiCache | `peach-redis-multicache-autoconfigure` | `peach-redis-multicache-starter` | `peach-redis-quickstart` |
| Stream | `peach-redis-stream-autoconfigure` | `peach-redis-stream-starter` | `peach-redis-quickstart` |

```mermaid
flowchart LR
    App[Business Service] --> Tool[Tool Starter]
    App --> Cache[MultiCache Starter]
    App --> Stream[Stream Starter]
    Tool --> Redis[(Redis)]
    Cache --> Redis
    Stream --> Redis
```

## Selection

- General Redis access: `peach-redis-tool-starter`.
- Local + Redis multi-level caching: `peach-redis-multicache-starter`.
- Redis Stream producer/consumer integration: `peach-redis-stream-starter`.

## Sample

Runnable sample code is in `peach-redis-quickstart`. `peach.redis` configures the client and `peach.multicache` configures application caches. Tool, MultiCache and Stream keep their own starters; the aggregated sample is not a production dependency. `vSetIfAbsent` returning false means the condition failed, not that Redis failed. Conditional writes with TTL use the TTL-capable entry instead of SETNX plus EXPIRE. Keep cache names in a bounded business domain. Stream XACKs after business success and leaves failures in the PEL.

### Pending recovery and DLQ

Consumer-group recovery is optional and remains at-least-once. The existing recovery tests require explicitly prepared Redis; no CI execution is claimed here.

- **Opt-in**: set `peach.redis.stream.recovery.enabled=true`. Only consumer groups support recovery. The business consumer must implement durable idempotency keyed by the event ID or business key before enabling this feature; broadcast mode is unsupported.
- **Algorithm**: a single scheduled worker pages through `XPENDING` in bounded batches, uses `XCLAIM` to take idle records, increases retry idle time exponentially from `min-idle` to `max-retry-delay`, and XACKs only after a successful business callback.
- **Dead letters**: upon `max-attempts`, append the original ID, source, delivery count and payload to an independent DLQ stream, then XACK the source only after successful persistence. The default is `<source-stream>:dlq`. DLQ XADD and source XACK are **not cross-key atomic**; crashes can duplicate DLQ records. De-duplicate by `sourceId`.
- **Operator replay, counters and reconciliation (Issues #87 / #93)**: inject `RedisStreamPendingRecovery`, call `backlog()` for PEL and DLQ counts, or explicitly call `replayDeadLetter(dlqRecordId)` to republish the *original* source fields using a new RecordId. The source/group/ID metadata must match. New DLQ records also carry the original Stream field map under an encoded `originalField:` prefix, so replay survives trimming of the source entry. Historical DLQ records still require the original source entry; absence fails closed. The DLQ audit record remains. Repeated manual calls can duplicate delivery: durable business idempotency is mandatory.
- **Cross-key DLQ/XACK crash gap (Issue #93)**: `deadLetterTransferState(dlqRecordId)` validates the DLQ source/group/ID and returns the exact source ID, whether it is still pending, and whether the original source record is available. Only exact ID lookup is performed (no full scan); it does **not** ACK, delete, replay or establish business completion. Suspend all group consumers/recovery and reconcile authoritative business state before any manual action.
- **Acceptance boundary**: at-least-once only. Redis failover/Cluster and alerting still need target-environment acceptance; this is not exactly-once. Application restarts retain PEL state.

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


**Acknowledgment and recovery boundary:** consumer groups XACK only after the business callback succeeds; failures remain pending in the PEL. Each service instance uses a unique consumer name and Spring manages the executor. Optional `XPENDING`/`XCLAIM` recovery, backoff and DLQ exist but are disabled by default; DLQ XADD and source XACK are not atomic across keys, and durable business idempotency is still required.

## Redis-only foundation (new)

The repository provides `peach-redis-autoconfigure`, `peach-redis-starter` and `peach-redis-quickstart`. The independent Jedis foundation does not create a `RedissonClient`; Tool / MultiCache / Stream each use their feature Starter. `peach-redis-common` has been removed; old consumers must explicitly migrate dependencies and cannot rely on the old combined artifact.

| Capability | Entry point | Important contract |
| --- | --- | --- |
| Redis-only / `peach-redis-starter` | `RedisConnectionFactory` / `RedisTemplate` / `StringRedisTemplate` | Jedis default; custom connection factories win; JSON values retain legacy Jackson2JsonRedisSerializer format |
| Tool / `peach-redis-tool-starter` | `RedisDao` | Depends on the new foundation; avoid SCAN on hot or huge keyspaces |
| MultiCache / `peach-redis-multicache-starter` | `MultiCacheManagerService` | Includes Tool, Caffeine and Hutool; invalidation remains best-effort |
| Stream / `peach-redis-stream-starter` | `RedisStreamHandler` | Uses generic `RedisConnectionFactory`, ACKs on success and leaves failures pending; optional Pending recovery, backoff and DLQ are disabled by default |

**Minimal dependency** (version is managed by the project parent POM):

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redis-starter</artifactId>
    <version>${revision}</version>
</dependency>
```

**Minimal configuration:** retain `peach.redis.mode / host / password / database`. Set `peach.redis.enabled=false` to disable the new auto-configuration, `peach.redis.ssl-enabled=true` for TLS and `peach.redis.jedis.max-total` for the connection budget. Existing `RedisConnectionFactory` wins; default pool `max-total=128`.

**Shortest path:** from the repository root run `mvn -pl peach-middleware/peach-redis/peach-redis-quickstart -am spring-boot:run`. Real Redis integration checks use explicitly enabled module tests; Docker is required for Testcontainers. The example needs no Redisson. Sa-Token and Auth/Setting/Message now use the independent foundation. Legacy `RedisConfig` is removed; actual old-release sessions still require rolling-upgrade acceptance.

## Consistency

- Pub/Sub invalidation carries the cache name and sender. Remote instances clear the whole cacheName in L1, not one business key.
- The first subscription and each resubscription clear only Caffeine L1 caches already created in the current JVM. Pub/Sub does not replay notifications missed while disconnected.
- Filling L1 reads the Redis PTTL and stores a bounded local deadline. A pure L1 hit does not call Redis. Do not use the local value when the remaining TTL has ended, the local deadline was evicted, or PTTL cannot be confirmed. A PTTL of -1 still follows Caffeine expiry.
- A normal build does not start Sentinel, Cluster, TLS or ACL. Those topologies, in-place reconnection and real legacy-session rollout need separate acceptance in the target environment.
- The gateway keeps its own reactive Lettuce client. Bounded Sa-Token SCAN is documented in the peach-satoken README.

## Boundaries

- Keys need a stable namespace and isolation dimensions. Do not put sensitive values in keys or logs.
- Caches need an explicit TTL, invalidation, reload and consistency policy. Do not authorize or take payments from L1 alone.
- Stream consumers need business idempotency and an explicit ACK, retry, backlog and failure policy.
- Pub/Sub, Stream and cache are not strong consistency or exactly-once.

## Coalescing concurrent cache misses

Reuse a `ConcurrentCacheLoads` instance and call `loads.load(key, loader)` on a miss. Include authorization scope, type, version and query criteria in the key. Overlapping calls in one process share the result for that key. After two seconds a waiter loads independently. Waiters receive loader failures and completed entries are removed. Load directly inside transactions and copy mutable results. The `shared` and `timeout` results of `peach.cache.load` track reuse and timeouts.
