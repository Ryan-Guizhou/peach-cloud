# peach-component

English | [中文](README.md)

`peach-component` aggregates reusable, business-neutral components shared across Peach Cloud services. Business services normally depend only on the corresponding `*-starter`; implementation and auto-configuration stay in `*-autoconfigure`, while runnable integration samples live in `*-quickstart`.

## Standard Structure

```mermaid
flowchart LR
    Business[Business Service] --> Starter[*-starter]
    Starter --> Auto[*-autoconfigure]
    Quick[*-quickstart] --> Starter
```

See the starter convention in the repository [README](../README.en-US.md) and [AGENTS.md](../AGENTS.md) section 5.

## Component Navigation

| Component | Responsibility | Quickstart |
| --- | --- | --- |
| [`peach-captcha`](peach-captcha/README.en-US.md) | Captcha generation, cache, validation and throttling | `peach-captcha-quickstart` |
| [`peach-code`](peach-code/README.en-US.md) | Code-generation foundations | `peach-code-quickstart` |
| [`peach-email`](peach-email/README.en-US.md) | SMTP, providers, templates, retry and idempotency | `peach-email-quickstart` |
| [`peach-initialize`](peach-initialize/README.en-US.md) | Application initialization orchestration | `peach-initialize-quickstart` |
| [`peach-observability`](peach-observability/README.en-US.md) | Metrics, tracing, RequestId and OTLP integration | Family integration guide |
| [`peach-scheduler`](peach-scheduler/README.en-US.md) | Scheduler execution SDK, providers and transports | `peach-scheduler-quickstart` |
| [`peach-storage`](peach-storage/README.en-US.md) | Unified storage contracts, providers, direct and multipart upload | `peach-store-quickstart` |
| [`peach-virtual-thread`](peach-virtual-thread/README.en-US.md) | Java 21 virtual-thread groups, backpressure, cancellation and lifecycle | `peach-virtual-thread-quickstart` |


Blocking-I/O business tasks use `peach-virtual-thread` as the single managed asynchronous execution component. No separate platform-thread-pool starter is provided.

## Development Convention

- `autoconfigure` contains properties, public contracts, defaults and extension assembly; no demos.
- `starter` is a minimal dependency aggregator and contains no complex implementation.
- `quickstart` depends on the starter, provides a minimal runnable verification path and is never a production dependency.
- Extra `core/common/provider/transport` modules require a real independent responsibility.
- A new starter capability must also provide a matching autoconfigure module, quickstart and bilingual family README.

## Build

```bash
mvn -pl peach-component -am test -Pdevelopment
```

Use each component README as the source for dependencies, configuration, APIs and production boundaries.
