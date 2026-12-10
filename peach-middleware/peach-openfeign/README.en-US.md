# peach-openfeign

English | [中文](README.md)

`peach-openfeign` is Peach Cloud's service-to-service HTTP governance starter, standardizing Same-Token, RequestId, timeouts, bounded retry, Sentinel and error boundaries. Business Feign contracts remain in each domain's `*-openfeign-external` module.

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-openfeign-autoconfigure` | Interceptors, timeout/retry, error governance, Sentinel and auto-configuration |
| `peach-openfeign-starter` | Business integration dependency entry point |

```mermaid
flowchart LR
    Service[Calling Service] --> Starter[peach-openfeign-starter]
    Starter --> Auto[peach-openfeign-autoconfigure]
    Contract[*-openfeign-external] --> Feign[Feign Client]
    Auto --> Feign
    Feign --> Remote[Target Service]
```

**Starter wiring contract:** `peach-openfeign-starter` explicitly includes `spring-cloud-starter-openfeign`, not merely optional Feign compile APIs. The named-client configuration merger is created only when a `FeignClientProperties` Bean is registered, preventing accidental missing-bean startup failures.

## Boundaries

- Propagate only project-defined Same-Token and RequestId by default; do not turn arbitrary business headers into implicit propagation.
- Retry only explicitly recoverable and safe calls; write requests are not blindly retried by default.
- Sentinel governs calls, while business fallback semantics remain the caller's responsibility.
- Large files should use dedicated storage channels rather than treating Feign as an unlimited relay.
