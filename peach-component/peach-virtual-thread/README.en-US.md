# peach-virtual-thread

Peach Cloud's Java 21 Virtual Thread Starter for **blocking I/O** workloads. It provides static business groups, bounded concurrency, pending-task control, `REJECT / BLOCK` backpressure, standard `ExecutorService` compatibility, managed `CompletableFuture` APIs, runtime snapshots, and graceful Spring shutdown.

[中文](./README.md)

<!-- doc-sync:positioning -->
## 1. When to Use It

Use this module to move blocking database, remote HTTP, object storage, email, and similar calls onto virtual threads while protecting real downstream resources with per-group capacity limits.

```mermaid
flowchart LR
    Service[Business Service] --> DB[database group]
    Service --> Remote[remote group]
    Service --> Storage[storage group]
    DB --> DBResource[(Database)]
    Remote --> API[Remote API]
    Storage --> OSS[Object Storage]
```

One task maps to one virtual thread; virtual threads are not pooled. Capacity formulas, the two permit levels, and backpressure waits are in the [guide](../../docs/virtual-thread-guide.md) (Chinese).

<!-- doc-sync:modules -->
## 2. Module Layout

```text
peach-virtual-thread/
├── peach-virtual-thread-autoconfigure/  # Public contract, concurrency, auto-config and lifecycle
├── peach-virtual-thread-starter/        # Minimal dependency aggregation for applications
├── peach-virtual-thread-quickstart/     # Runnable integration examples
├── README.md
└── README.en-US.md
```

<!-- doc-sync:quick-start -->
## Quick Start

Runnable sample code is in `peach-virtual-thread-quickstart`. Configure the `database` group with BLOCK and the `burst` group with REJECT, then the sample shows grouped submission, capacity rejection, and managed future cancellation. Inject `VirtualExecutorService` with `@VirtualGroup`. Cancellation and shutdown constraints are in section 6.

## 4. Choosing an API

| Scenario | Recommended API | Notes |
| --- | --- | --- |
| Migrating from a traditional executor | `submit(...)` | Keeps the familiar `ExecutorService` / `Future` model |
| Asynchronous result composition | `supplyAsync(...)` / `runAsync(...)` | Returns a starter-managed `CompletableFuture` |
| Routing dynamically by group name | `VirtualExecutorRegistry` | Still passes through that group's concurrency and backpressure controls |
| Fire-and-forget | `execute(...)` | No Future captures failures, so exception semantics must be understood |

When starter-managed cancellation must stay linked to the real virtual-thread lifecycle, do not replace the starter's `supplyAsync` with JDK `CompletableFuture.supplyAsync(fn, executor)`.

<!-- doc-sync:capacity -->
## 5. Capacity and Backpressure

Each group bounds tasks that are running and tasks that are admitted but not yet running. `REJECT` fails immediately when capacity is full. `BLOCK` only waits for admission, and that wait is bounded and interruptible. The formulas and permit release are in the [guide](../../docs/virtual-thread-guide.md) (Chinese).

Set production capacity from the database pool, HTTP client concurrency, and storage throughput. Virtual threads make waiting cheaper. They do not add downstream capacity.

<!-- doc-sync:production-boundaries -->
## 6. Production Boundaries

- **Transactions**: switching threads does not automatically propagate the original Spring transaction context. Define a new transaction boundary inside asynchronous work or use a business-level consistency pattern when required.
- **Cancellation**: `cancel(true)` only requests an interrupt. It does not prove the business call has stopped. Permit release is in the guide.
- **Shutdown**: all groups share one `shutdown-await` budget. The shutdown sequence is in the guide. Do not call `shutdown` from a business request.
- **Dynamic configuration**: groups and capacities are startup-time static configuration; runtime hot resizing is not currently promised.
- **Workload**: the starter targets blocking I/O and is not a replacement for a dedicated CPU-bound execution strategy.

<!-- doc-sync:docs -->
## 7. Further Documentation

| Document | Content |
| --- | --- |
| [Guide](../../docs/virtual-thread-guide.md) | Dual capacity, permits, submission and cancellation, shutdown, configuration, and public API (Chinese) |

The README covers when to use the starter, which API to call, and production boundaries. Capacity formulas, permits, the full configuration, and shutdown steps are in the guide.
