# peach-code

English | [中文](README.md)

Allocate business codes by `CODE_TYPE`. MySQL row locks and a permanent ledger enforce durable uniqueness; an optional Redis atomic script synchronizes sequence watermarks under the same row lock.

## Integration

| Module | Responsibility |
| --- | --- |
| `peach-code-autoconfigure` | APIs, JDBC allocation, optional Redis coordination, auto-configuration |
| `peach-code-starter` | Minimal dependency aggregation for applications |
| `peach-code-quickstart` | Real JDBC integration and public capability samples |

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-code-starter</artifactId>
</dependency>
```

Deploy the [rule table](../../sql/PEACH_CODE_RULE.sql) and the permanent allocation ledger `PEACH_CODE_ISSUED`, then provision one rule per business type. Auto-configuration requires `JdbcTemplate` and uses a dedicated JDBC transaction manager for that same data source; without JDBC it does not register a default generator. Redis is optional: synchronization activates only when the application supplies Spring Data Redis and a `StringRedisTemplate`. The component does not create a Redis client.

```java
String menuCode = codeGenerator.next("MENU");         // M00001
String roleCode = codeGenerator.next("ROLE");         // R00001
String resourceCode = codeGenerator.next("RESOURCE"); // RES00001
String functionCode = codeGenerator.next("FUNCTION"); // F00001
```

The argument is a stable type, rather than the output prefix. `MENU / ROLE / RESOURCE / FUNCTION` initially use `M / R / RES / F` and five numeric digits. Codes contain no inserted underscore. Type arguments ignore case; prefixes retain their configured case. Type and prefix accept 1–32 letters, digits or hyphens, with a letter or digit first.

Editing the rule's `CODE_PREFIX`, `MAX_CODE_WIDTH`, or `STATUS` affects the next allocation that acquires the row lock; already issued codes never change. Width is 1–18. Disabled, missing, or invalid rules, overflow, and code collisions all reject allocation. `ORG_ID` is an ownership field, not a sequence dimension: one `CODE_TYPE` shares a single sequence per database.

## Consistency and failure handling

```mermaid
flowchart TD
    A["next(codeType)"] --> B["MySQL REQUIRES_NEW / READ_COMMITTED"]
    B --> C["Lock the CODE_TYPE rule and read the latest configuration"]
    C --> D["Merge CURRENT_VALUE with the ledger maximum"]
    D --> E["Optional Redis atomic merge and increment"]
    E --> F["Insert the unique ledger row and persist the watermark"]
    F --> G["Return the code after commit"]
```

- Every instance always allocates through the same MySQL path. Redis never allocates on its own; timeouts, missing keys, loss, or disablement fall back to the database path that holds the row lock and catch up afterwards.
- A Redis-ahead watermark must be persisted in MySQL before a code is returned; a database failure raises. A Redis reservation rolled back in the database creates a gap, and an unclear commit or business rollback may also create gaps. Numbers are never recycled.
- The ledger's `CODE_VALUE` unique constraint guards historical formatting and cross-type prefix collisions. Resolve colliding rules; the component does not silently skip collisions.
- Lowering `CURRENT_VALUE` cannot move below codes already issued in the ledger. The ledger must be retained permanently and must not be deleted with business data; a restore must recover both ledger and watermark. Business tables should still keep their own unique constraints.
- InnoDB row locks serialize each type. Database and Redis operations use their configured connection, command and lock-wait timeouts. A MySQL outage never switches allocation to Redis or memory.

```yaml
peach:
  code:
    enabled: true
    redis-enabled: true
    redis-key-prefix: "peach:code:sequence:v2:"
```

These are the defaults. Redis keys are the prefix plus the stable type, with no TTL. The numeric script preserves exact 18-digit integers.

## Upgrade and verification

Stop all legacy allocators and retries before upgrading. Apply the repository versioned migration, reconcile historical MySQL and Redis maximum watermarks per type, and seed all historical business codes into the ledger before restoring traffic. Do not mix legacy prefix callers with the new API; replacing the Java dependency alone is insufficient. Previously deleted data and Redis allocations absent from business tables require historical records to reconstruct safe watermarks.

```bash
mvn -pl peach-component/peach-code/peach-code-autoconfigure,peach-component/peach-code/peach-code-quickstart -am test
```

Tests cover real H2 transactions and concurrency, live rule edits, ledger collisions, rollback gaps, and Redis outage recovery, plus Testcontainers MySQL 8.4 row-lock and fault injection and Redis 7.4 Lua precision and recovery. Container tests are skipped when Docker is unavailable and do not prove production MySQL/Redis acceptance. The in-memory implementation remains a quickstart test fixture only; runtime allocation uses JDBC.

Runnable sample code is in `peach-code-quickstart` and uses real JDBC. Deploy `PEACH_CODE_RULE` and `PEACH_CODE_ISSUED`; the rule table alone is not enough. Each start consumes real sequence values. Disable Redis coordination for this application with `peach.code.redis-enabled=false`; do not turn off Redis for every application in the shared family configuration.
