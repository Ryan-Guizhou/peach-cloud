# peach-scheduled

English | [中文](README.md)

- Last updated: 2026-08-14
- artifactId: `peach-scheduled`
- Type: scheduler control-plane service (standalone Spring Boot app)
- Target stack: Java 21, Spring Boot 3.5.4
- Nacos service name: `peach-scheduler`

## Purpose

`peach-scheduled` is the **control plane** for Peach Cloud scheduling. It manages job definitions, execution records, state machines, Quartz cluster triggers, RocketMQ Outbox dispatch, lease claims, result ingestion, manual audit, and recovery loops.

The executor SDK lives in `peach-component/peach-scheduler`. Business handlers run in business microservices, not in this service.

**Provided:**

- Job CRUD and lifecycle operations
- Execution occurrences, claim, retry, and concurrency control
- Handler whitelist registration and heartbeat
- Quartz JDBC cluster triggering
- Admin APIs and internal claim/register APIs

**Not provided:**

- Long-running business handler execution
- Exactly-once semantics
- Reliable rollback for RUNNING executions
- Dynamic code execution from the admin UI
- A separate RBAC system (uses Peach Auth `scheduler:*` permissions)

Reliability model:

```text
At-Least-Once Delivery + JDBC Atomic Claim + Idempotent Business Handler
```

## Submodules

| Module | Responsibility |
| --- | --- |
| `peach-scheduled-common` | States, events, constants, permission codes |
| `peach-scheduled-entity` | DO, DTO, QO, VO |
| `peach-scheduled-service` | Core services, reconciler, trigger, state machines, DAO |
| `peach-scheduled-rest` | `/scheduler/**` admin APIs, `/internal/scheduler/**` internal APIs |
| `peach-scheduled-openfeign-external` | Feign clients for business-side claim and handler registration |
| `peach-scheduled-launch` | Boot entry and runtime configuration |

## Core Services

| Service | Description |
| --- | --- |
| `SchedulerReconciler` | Syncs `PEACH_SCHEDULER_JOB` to Quartz (`QRTZ_*`) |
| `SchedulerTriggerService` | Creates executions and dispatches commands |
| `SchedulerExecutionLifecycleService` | Execution transitions, claim, complete |
| `SchedulerRetryRecoveryService` | Lease recovery, due retries, deferred dispatch |
| `RocketJobDispatcher` | Default `JobDispatcher` via `MqOutboxPublisher` |
| `SchedulerExecutionResultConsumer` | Consumes `scheduler-execution-result` |

## Architecture

Source: `docs/architecture/peach-scheduler-platform.drawio`

```text
Admin UI → peach-scheduled-rest
  → PEACH_SCHEDULER_JOB (JDBC source of truth)
  → SchedulerReconciler → Quartz
  → PEACH_SCHEDULER_EXECUTION
  → RocketMQ scheduler-execute-{app}
  → business peach-scheduler-starter
  → claim + @PeachJob + scheduler-execution-result
```

## State Machines

**Job:** `DRAFT → ENABLED ⇄ PAUSED → DISABLED → DELETED`

**Execution:** `CREATED → QUEUED → RUNNING → SUCCEEDED / RETRY_WAIT / TIMED_OUT / DEAD / CANCELLED / SKIPPED`

State is persisted in JDBC with optimistic locking (`state + version`). Spring StateMachine is rebuilt from JDBC on each transition.

Manual retry is allowed only in `RETRY_WAIT`. Manual cancel is allowed only in `CREATED/QUEUED/RETRY_WAIT`.

## Concurrency Policies

| Policy | Behavior |
| --- | --- |
| `ALLOW` | Dispatch immediately |
| `SKIP_IF_RUNNING` | Create occurrence, then mark `SKIPPED` |
| `DISALLOW` | Keep `CREATED`, dispatch sequentially via recovery loop |

## REST APIs

### Admin APIs (authenticated, `scheduler:*` permissions)

- `/scheduler/jobs` — list, detail, create, update, enable/disable/pause/resume/run, delete, cron preview
- `/scheduler/executions` — list, detail, manual retry/cancel
- `/scheduler/handlers` — registered handler list

Permission codes: `SchedulerPermissions`.

### Internal APIs (Same-Token, not public)

- `POST /internal/scheduler/executions/{id}/claim`
- `POST /internal/scheduler/handlers/register`

## Configuration

```yaml
spring:
  application:
    name: peach-scheduler
  quartz:
    job-store-type: jdbc
    jdbc:
      initialize-schema: never

peach:
  scheduler:
    provider: quartz
    rocket:
      require-jdbc: true
```

| Key | Default | Description |
| --- | --- | --- |
| `peach.scheduler.provider` | `quartz` | Active SchedulingProvider id |
| `peach.scheduler.service.reconcile-delay-ms` | `5000` | Job-to-Quartz sync interval |
| `peach.scheduler.service.recovery-delay-ms` | `5000` | Interval in milliseconds for lease recovery, retries and unclaimed commands |
| `peach.scheduler.service.deferred-delay-ms` | `2000` | Deferred scan interval in milliseconds. Defaults to the explicitly configured recovery interval when present. Each scan selects the oldest pending occurrence per idle job. |
| `peach.scheduler.service.handler-offline-scan-ms` | `60000` | Handler offline scan interval |

RocketMQ topics:

- `scheduler-execute-{applicationName}` — dispatch commands to business apps
- `scheduler-execution-result` — ingest execution results

## SQL

Scripts are under repository `sql/`. See `sql/README.md`.

Core tables: `PEACH_SCHEDULER_*`, `QRTZ_*`, `MQ_OUTBOX_EVENT`, `MQ_CONSUME_RECORD`.

MyBatis XML:

```text
peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/
```

## Business Integration Checklist

1. Add `peach-scheduler-starter` and `peach-scheduled-openfeign-external` to business services.
2. Implement `@PeachJob` handlers and a fixed-topic `@MqConsumer`.
3. Create jobs in the control plane with matching `applicationName` and whitelisted `handlerName`.
4. Ensure Feign reaches service `peach-scheduler` with Same-Token propagation.

## Security Boundaries

- No dynamic executable expressions from the admin UI.
- No credential fields in job parameter JSON.
- Logs must not contain full DTOs or secrets.
- Internal APIs require Same-Token, not user login.
- All writes use optimistic locking.

## Production Checklist

1. Run scheduler SQL scripts from `sql/` (or `ALL_TABLE_CREATE.sql`).
2. Use MySQL Quartz JDBC JobStore; keep `initialize-schema=never`.
3. Pre-create RocketMQ topics.
4. Keep `/internal/scheduler/**` internal-only.
5. Configure retention for execution/audit/outbox/consume tables.

## Verification

```bash
mvn -f peach-scheduled/pom.xml -Dmaven.test.skip=true package -Pdevelopment
node scripts/check-utf8.mjs
git diff --check -- peach-scheduled sql
```

## Troubleshooting

| Symptom | Check | Action |
| --- | --- | --- |
| Job never fires | job state, `SYNC_STATUS` | inspect reconciler logs and `LAST_SYNC_ERROR` |
| Quartz fires but no execution | trigger service, job state | ensure job is `ENABLED` |
| Business receives no MQ | outbox status, topic name | inspect `MQ_OUTBOX_EVENT` |
| Claim rejected | execution state/version | verify `QUEUED` and Same-Token |
| Handler missing in UI | handler registry heartbeat | verify business Feign registration |
| Durability startup failure | JDBC tables/beans | run SQL scripts, disable memory stores |

## Project conventions

- Backend documentation follows the current peach-cloud baseline: Java 21, Spring Boot 3.5.4, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0.
- Frontend documentation applies only to peach-cloud-front, which is a separate Vue 3 + Vite + TypeScript project and is not part of the Maven reactor.
- Source, scripts, SQL, and Markdown files must stay UTF-8 without BOM. Do not document generated output such as 	arget/, .flattened-pom.xml, dependency caches, or IDE files as source layout.
- Commands and examples must be verifiable against the current repository. Do not include real secrets, tokens, private keys, production passwords, signed URLs, or complete sensitive payloads.

### Scheduler service demos and filtering

Handler management retains online and offline records and displays only heartbeat status, with server filtering by application, keyword and online status. There is no Handler enabled switch or schema migration requirement. Task lifecycle enable/disable remains available. Execution cards filter by execution ID, job code, state, trigger source, executor and scheduled time range.

Launch auth and setting from their existing application entry points in IDEA with the normal `dev` (or `docker`) profile. Local application YAML retains startup and Nacos imports; Nacos manages scheduler, virtual-thread, Outbox and RocketMQ settings. Services automatically register `authSchedulerDemo` and `settingSchedulerDemo` and share the same infrastructure environment with the control plane. The demo handlers return success without modifying business data.

Once both Handlers appear online, inspect their automatically registered tasks: auth uses a Cron schedule every minute; setting uses a fixed interval of 60 seconds. Review the centrally configured initial state before testing. Real execution verification requires live services; compilation and simulated responses do not establish successful registration or execution.


## Automatic task registration

Services declare stable `jobCode` and `jobName` in `@PeachJob` and supply complete defaults through Nacos `peach.scheduler.executor.jobs[handlerName]`: schedule, time zone, misfire and concurrency policies, timeout, retries, parameters and initial state. The control plane validates the definition on first registration and creates the task. Missing metadata permits Handler registration and heartbeats only, without creating a placeholder draft. Later heartbeats preserve schedules, parameters and lifecycle or deleted states maintained by administrators. Additional tasks may use the same Handler. Initial state is managed centrally.
