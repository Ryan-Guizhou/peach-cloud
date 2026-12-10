# peach-scheduler

English | [中文](README.md)

- Last updated: 2026-09-11
- artifactId: `peach-scheduler`
- Type: distributed scheduler executor SDK (Provider SPI + RocketMQ transport)
- Target stack: Java 21, Spring Boot 3.5.4

## Purpose

`peach-component/peach-scheduler` is the **executor-side** component of Peach Cloud scheduling. Business services use it to register `@PeachJob` handlers, consume execution commands from the control plane, claim leases, run business logic, and report results.

**Provided:**

- Business task SDK (`@PeachJob`, `JobHandler`, `PeachJobExecutor`)
- Scheduling Provider SPI and the default Quartz implementation
- RocketMQ command/result transport with JDBC Outbox and consume-idempotency adapters
- Handler execution isolation through the `peach-virtual-thread` scheduler group
- `peach-scheduler-starter` aggregation dependency

**Not provided:**

- Job definitions, execution history, admin APIs, state machines, or manual audit (handled by `peach-scheduled`)
- Exactly-once semantics; production reliability is `At-Least-Once + JDBC Claim + idempotent handlers`

| Module | Role |
| --- | --- |
| `peach-scheduler` | Executor SDK embedded in business services |
| `peach-scheduled` | Standalone scheduler control-plane service |

## Submodules

| Submodule | Responsibility |
| --- | --- |
| `peach-scheduler-core` | Annotations, contracts, Provider/Dispatcher/Transport SPI |
| `peach-scheduler-autoconfigure` | Auto-configuration, handler registration, default executor |
| `peach-scheduler-provider-quartz` | Quartz `SchedulingProvider` and trigger bridge |
| `peach-scheduler-transport-rocket` | RocketMQ transport and JDBC durability stores |
| `peach-scheduler-starter` | Business integration starter |
| `peach-scheduler-quickstart` | Real control-plane, Handler / Claim / execution and result-reporting integration |

JDBC claim tokens, the 500-row batch cap, and duplicate delivery are in the [guide](../../docs/scheduler-guide.md) (Chinese). Production reliability remains at-least-once, plus a JDBC claim and an idempotent handler.

## Core Objects

| Object | Description |
| --- | --- |
| `@PeachJob` | Declares handler name and description |
| `JobHandler` | Business entry point |
| `PeachJobExecutor` | Orchestrates claim, managed virtual-thread execution, and result reporting |
| `ExecutionLeaseClient` | Claims execution lease from the control plane |
| `ExecutionResultReporter` | Publishes execution results via RocketMQ Outbox |
| `SchedulingProvider` | Scheduling engine SPI |

Runnable sample code is `DemoSchedulerExecutionConsumer` in `peach-scheduler-quickstart`. It requires the real control plane, Broker and JDBC Outbox tables. A claim stub is not a lease.

## Configuration Keys

| Key | Default | Description |
| --- | --- | --- |
| `peach.scheduler.enabled` | `true` | Enable executor auto-configuration |
| `peach.scheduler.executor.application-name` | none | Must match control-plane job `applicationName` |
| `peach.scheduler.executor.default-timeout-ms` | `1800000` | Default handler wait timeout |
| `peach.scheduler.rocket.require-jdbc` | `false` | Fail fast if durable JDBC stores are missing |
| `peach.scheduler.quartz.group` | `PEACH_SCHEDULER` | Quartz job/trigger group |
| `peach.virtual-thread.groups.scheduler.max-concurrency` | `256` | Maximum concurrent scheduler handler executions |
| `peach.virtual-thread.groups.scheduler.max-pending` | `512` | Maximum pending scheduler handler executions |

Execution flow, the Provider SPI, SQL and troubleshooting are in the [guide](../../docs/scheduler-guide.md) (Chinese).

## Boundaries

- Handlers must not depend on Quartz APIs or execute dynamic code from the admin UI.
- Use `peach.virtual-thread.groups.scheduler` for blocking IO handler execution; do not create ad-hoc thread pools.
- Quartz triggers and listener lifecycle threads remain platform-thread concerns unless explicitly migrated and verified.
- Do not log full payloads or credentials.
- Timeout means control-plane wait timeout, not guaranteed rollback of external side effects.

## Verification

```bash
mvn -f peach-component/peach-scheduler/pom.xml -Dmaven.test.skip=true package -Pdevelopment
node scripts/check-utf8.mjs
```

## Service task registration

Services declare stable `jobCode` and `jobName` in `@PeachJob` and supply complete defaults through Nacos `peach.scheduler.executor.jobs[handlerName]`: schedule, time zone, misfire and concurrency policies, timeout, retries, parameters and initial state. The control plane validates the definition on first registration and creates the task. Missing metadata permits Handler registration and heartbeats only, without creating a placeholder draft. Later heartbeats preserve schedules, parameters and lifecycle or deleted states maintained by administrators. Additional tasks may use the same Handler. Initial state is managed centrally.

Launch auth and setting from their existing IDEA entry points with the normal profile. Nacos supplies valid default schedules. `peach-scheduler-quickstart` integrates with the real control plane and Broker.
