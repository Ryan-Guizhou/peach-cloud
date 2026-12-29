# peach-redission

English | [中文](README.md)

`peach-redission` (historical artifact/directory spelling retained for compatibility) provides four independent Redisson-based starters: distributed lock, delay queue, bloom filter and repeat guard. Shared Redisson foundations live in `peach-redission-common`.

## Purpose and compatibility

**Redisson is a Redis client with higher-level distributed data structures and coordination primitives.** The project's `peach-redission` is a Maven aggregator for locks, duplicate submission protection, delayed queues and segmented bloom filters. Choose the feature Starter you need. The historical directory/artifact and some Java package spellings use `redission`; **this is not a separate client product**.

**Current baseline:** Java 21 / Spring Boot 3.5.4 / Redisson 3.50.0. Independent `peach-redisson-autoconfigure` and `peach-redisson-starter` require no Jedis. Old `peach-redis-common` / `RedisConfig` have been removed from this repository. Default auto-configuration still backs off when an application supplies its own `RedissonClient`. See [Issue #18](https://github.com/Ryan-Guizhou/peach-cloud/issues/18).

With the queue Starter installed, `peach.delay.queue.enabled` defaults to `true`. Set it to `false` before deploying into an environment whose old-protocol messages are not drained. Historic draining, external business fencing and Redis failover still need acceptance in the target environment.

## Sentinel ACL and Cluster safeguards (Issue #49)

The independent `peach-redisson-starter` retains `peach.redis.mode / host / username / password` and adds optional `peach.redis.sentinel-username` and `peach.redis.sentinel-password` for Sentinel-specific credentials. Leaving these blank preserves existing behavior. Redisson TLS continues to use `peach.redis.redisson.ssl-enable`, independently of Jedis `peach.redis.ssl-enabled`. A nonzero database in Cluster mode fails at startup rather than silently accessing database zero. Production ACL, certificates and failover still require separate acceptance. The two Nacos templates share the same names and must never embed real credentials.

Dynamic Bloom namespaces use a bounded local segment-handle cache (`peach.redis.bloom.local-cache-maximum-size`, default `4096`), with LRU eviction. The segment directory itself is always read from Redis to preserve cross-instance visibility; disabling `enable-local-cache` bypasses this handle cache.

**Managed DelayQueue callbacks:** Automatic `ConsumerTask.execute` dispatch uses the `peach-virtual-thread` static group `delayqueue-worker` and never creates a private platform worker pool. Platform scheduler threads remain only for polling and lease heartbeat. Configure `peach.virtual-thread.groups.delayqueue-worker` with `max-concurrency` matching `peach.delay.queue.worker-count`, `max-pending: 0`, and `backpressure: REJECT`. The enabled Starter fails startup when the group is absent. Manual `pollOnce` remains synchronous on the caller's thread.

## Complete capability matrix

| Capability / starter | Public API | Current functionality | Example use | Current limitation |
| --- | --- | --- | --- | --- |
| Redisson client foundation / `peach-redisson-starter` | `RedissonClient` / `PeachRedissonAutoConfiguration` | Independent single/Sentinel/Cluster, SSL, pools, custom-bean backoff | Redisson-only services | Preserves `peach.redis.*` and JsonJacksonCodec; production TLS/topology integration validation is still required |
| Shared support / `peach-redission-common` | `RedissionDataHandle`, `LockInfoHandleFactory`, `LocalCacheLock` | Redisson KV wrapper, lock-key resolution, local mutex support | Internal shared lock/repeat support | Does not create clients; TimeUnit precision and held-lock lifetime fixed; 256 local lock stripes may contend across keys |
| `peach-redission-distributedlock-starter` | `@DistrbutedLock`, `DistributedLockTemplate`, `DistributedLocker` | Reentrant, fair, read/write lock strategies; annotation or programmatic locking; wait timeout | Inventory, account state, scheduler coordination | Historic annotation spelling; distinguish watchdog and explicit lease; retain database guards for critical operations |
| `peach-redission-repeat-starter` | `@RepeatLimit` | Restrict concurrent submissions per business key, or reject repeats for a post-success window | Checkout, form submit, duplicate execution | Failure to persist a success marker raises an uncertain-result error; verify durable business state before retry |
| `peach-redission-delayqueue-starter` | `DelayQueueContext`, `ConsumerTask`, `RedisDelayQueue` | One reliable Lua-backed queue: atomic claims, heartbeats, fenced ACK, bounded retries, DLQ and replay; isolated topic partitions | Order expiry and delayed business jobs | Legacy Redisson queue messages must be drained before switching; at-least-once, not exactly-once |
| `peach-redission-bloomfilter-starter` | `BloomFilterService`, `BloomStatus`, `KeyNamingStrategy` / `BloomScalePolicy` / `CodecProvider` SPIs | Membership pre-check, batch add/query, segmented scaling, status/clear, extension SPI | SKU and content prefilters | Counters are per segment; old counters are lazily approximated from filter bits; segment lists are loaded from Redis to avoid stale cross-node negatives; authoritative lookup remains required |

### Which module should I use?

- **Lock:** use `DistributedLockTemplate` or annotation for resources shared across service instances; business side effects still need idempotency or version checks.
- **Duplicate submit:** `@RepeatLimit` rejects repeated requests in a window; payment/order creation also requires uniqueness and durable idempotency.
- **Delayed tasks:** `DelayQueueContext` uses the single reliable queue. Use the stable message-ID overload to reject duplicates; drain the historical Redisson queue before a deployment cutover.
- **Segment metadata migration:** New counters include a segment identifier; the old shared counter remains for rollback. On first access an old segment's count is estimated with `count()` (approximate), and segment names are no longer cached as an uninvalidated local snapshot. Validate mixed-version rollout and rollback.
- **Membership prefilter:** Bloom filters reduce unnecessary lookups, but positive results require authoritative lookup; errors reading Redis metadata must not mean “definitely absent”.
- **RedisTemplate / Stream / Caffeine + Redis caching:** use [peach-redis](../peach-redis/README.en-US.md).

### Minimal Maven dependency (current repository)

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redission-distributedlock-starter</artifactId>
    <version>${revision}</version>
</dependency>
```

Lock, repeat, bloom and delay queue Starters include the independent `peach-redisson-starter`, without Jedis. An application-provided `RedissonClient` wins. The old mixed `peach-redis-common` is deleted; downstream consumers must migrate dependencies and use the actual published artifact version.

**Assembly boundary:** use `@SpringBootApplication(scanBasePackages = "com.peach")` for these repository business entry points without adding `@ComponentScan`, preserving Boot's auto-configuration scan filters. Bloom accepts an application-provided `RedissonClient` with any bean name. If the default client is disabled while locking remains required, supply a replacement client. Scan rules are in the repository root README. If the default client is disabled while locking remains required, supply a replacement `RedissonClient`.

### Minimal development configuration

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

Redisson-only uses the same `peach.redis.*` topology keys and JsonJacksonCodec, without the removed `RedisConfig`. Keep credentials out of logs and validate TLS/Sentinel/Cluster in the target deployment.

### Minimal programmatic lock example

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

Lock names follow current business naming rules; do not change keys during rolling upgrades or old/new instances may no longer coordinate. This example does not replace database transactions or durable consistency.

### Reliability and data migration boundaries

| Situation | Current interpretation |
| --- | --- |
| Redis disconnect / lock acquisition failure | Stop critical unprotected actions; do not silently downgrade to JVM-local locking |
| Failure to persist duplicate guard | Business work may have succeeded without the guard; investigate and enforce business idempotency |
| Delayed-queue worker crash | The current Lua queue supports lease-based recovery and fenced ACK; historic Redisson queue data must be drained before cutover |
| Bloom segment metadata unavailable | Do not use a negative response for irreversible business decisions; query the source of truth |
| Changing lock keys, codec or message payloads | Validate stored data, queue state, mixed-version rollout and rollback before deployment |


## Redisson dependency-closure cleanup (Issue #43)

`peach-redission-common`, Bloom, DistributedLock and DelayQueue autoconfigure and feature Starters use the independent Redisson foundation; they do not depend on the deleted `peach-redis-common`. The former `RedisConfig` is no longer provided; rollback requires a separately preserved historical deployment artifact.

## Structure

**Dependency model:** each feature Starter → `peach-redisson-starter` → `peach-redisson-autoconfigure` → RedissonClient. `peach-redission-common` remains the historical shared lock naming / utility module, not an independent client factory.


| Capability | Autoconfigure | Starter | Quickstart |
| --- | --- | --- | --- |
| Distributed Lock | `peach-redission-distributedlock-autoconfigure` | `peach-redission-distributedlock-starter` | `peach-redission-quickstart` |
| Delay Queue | `peach-redission-delayqueue-autoconfigure` | `peach-redission-delayqueue-starter` | `peach-redission-quickstart` |
| Bloom Filter | `peach-redission-bloomfilter-autoconfigure` | `peach-redission-bloomfilter-starter` | `peach-redission-quickstart` |
| Repeat Guard | `peach-redission-repeat-autoconfigure` | `peach-redission-repeat-starter` | `peach-redission-quickstart` |

```mermaid
flowchart LR
    App[Business Service] --> Lock[Lock Starter]
    App --> Queue[DelayQueue Starter]
    App --> Bloom[BloomFilter Starter]
    App --> Repeat[Repeat Starter]
    Lock --> Redisson[(Redisson)]
    Queue --> Redisson
    Bloom --> Redisson
    Repeat --> Redisson
```

## Quick Start

Runnable sample code is in `peach-redission-quickstart`. Production modules depend only on the starters they use.

Wrap the critical section with `DistributedLockTemplate.call` or `@DistrbutedLock`. Annotations apply only through the Spring proxy. Use one lock-name strategy for one business action. Keep the wait limit inside the caller budget, propagate failure, and do not continue without the lock. The template releases the lock. Database uniqueness and state checks remain.

`@RepeatLimit` covers only the configured entry and success window. It is not a database unique constraint. Use a stable business identity. If the success mark cannot be stored, the result is unknown: check business state before retrying.

Delay-queue publishers and `ConsumerTask` share one topic. Return only after the real business action finishes. `delayqueue-worker` is a managed group: match `max-concurrency` to `peach.delay.queue.worker-count`, set `max-pending: 0` and `backpressure: REJECT`. Startup fails when the group is missing.

A Bloom "might exist" result is only a pre-filter. Register `KeyNamingStrategy`, `CodecProvider` and `BloomScalePolicy` through SPI. Changing naming or codec changes the meaning of existing data. Warmup is not a database migration.

## Repeat guard and lock lifecycle fixes

- `RedissionDataHandle#getDuration(long, TimeUnit)` now preserves `NANOSECONDS`, `MICROSECONDS`, `MILLISECONDS` and other units instead of silently treating subsecond durations as seconds.
- `LocalCacheLock` retains `getLock(key, fair)` but uses 256 bounded fair lock stripes, avoiding expiration of held lock objects. Unrelated keys can contend on the same stripe.
- `@RepeatLimit` now uses only the distributed Redisson lock for cross-instance exclusion. If the success marker cannot be persisted **after the business action succeeds**, the caller receives an explicit uncertain-result exception rather than false success. **Do not retry blindly**; query the durable order/idempotency state first.

## Boundaries

- Distributed locks protect the smallest critical section and do not replace database uniqueness, transactions or state validation.
- Delay-queue consumers handle duplicates, retry and business idempotency.
- A bloom-filter "might exist" result requires authoritative lookup and cannot decide authorization, balance or uniqueness by itself.
- Repeat-guard keys come from stable business semantics and do not replace real idempotency design.
- Historical `redission` spelling is compatibility-only and is not a naming template for new modules.

### Lock and repeat annotation scope

`@DistrbutedLock` and `@RepeatLimit` support both class-level and method-level declarations. Method-level configuration takes precedence and each proxied invocation runs one advice. Class-level annotations now affect public methods invoked through Spring AOP proxies; audit existing class annotations before rolling out to avoid unexpected serialization or rejection. Self-invocation still bypasses Spring AOP. `DistributedLocker#getLock` returns a lock handle without acquiring it; use `lock` or `tryLock` explicitly. Interrupted lock attempts return `false` while preserving the thread's interruption flag.

## Organization-scoped resources

Use the same name and parameter order for readers and writers. For example, annotate a proxied Spring method with `@DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true, lockType = LockType.READ, waitTime = 2)`. Use `WRITE` for configuration changes. The default unit is seconds. With `scoped` enabled, the aspect gets the organization from the audit context and hashes the ordered, length-prefixed components. Background jobs can use `LockScope.resource(orgId, id)` with trusted record identifiers as the single template resource key. The default keeps legacy keys.

With `@RepeatLimit`, `durationTime = 0` guards concurrent entry only. Positive values are seconds after success. In scoped mode, completed void methods count as successful. Null values from non-void methods and failed Peach responses skip the marker. With an outer transaction, marking waits for commit and release waits for completion. Lock acquisition failures prevent execution. Recheck state on database writes.

Use `peach.lock.wait` to inspect wait times by lock type and outcome (acquired, busy, interrupted or error). Tags omit organization, user and resource keys.

When distributed locks are configured, registered method validation processors prepend constraint checks to existing advisors so invalid arguments are rejected before Redis access. Interactive creation and manual triggers use `RepeatLimit.INTERACTIVE_SECONDS` to reject duplicates for two seconds after success.
