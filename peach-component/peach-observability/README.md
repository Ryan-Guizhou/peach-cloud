# peach-observability

[English](README.en-US.md) | 中文

`peach-observability` 是 Peach Cloud 的统一可观测性接入组件，封装 Actuator/Prometheus、Micrometer Tracing、OpenTelemetry OTLP 和 Servlet RequestId 关联能力。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-observability-autoconfigure` | Properties、RequestId 契约、条件自动配置与 Servlet 集成 |
| `peach-observability-starter` | 业务接入依赖入口 |

```mermaid
flowchart LR
    App[业务服务] --> Starter[peach-observability-starter]
    Starter --> Auto[peach-observability-autoconfigure]
    Auto --> Metrics[Metrics]
    Auto --> Trace[Tracing / OTLP]
    Auto --> Req[RequestId]
```

业务服务依赖：

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-observability-starter</artifactId>
</dependency>
```

Peach 公开入口是 `RequestIdResolver` / `RequestIdGenerator` 与 Servlet `RequestIdServletFilter`。指标、Trace 和 OTLP 导出由 starter 引入的 Actuator、Micrometer 与 OpenTelemetry 官方自动配置负责，使用 `management.*`。

## 边界

- 组件不部署 Prometheus、Grafana、Loki、Tempo 或 Collector。
- Actuator 端点暴露由应用和网络安全策略决定，敏感端点不得直接公开。
- `requestId`、`traceId`、`spanId` 职责不同，不应混用。
- Servlet 异步重新分派（`DispatcherType.ASYNC`）时复用请求属性中的原始 `requestId`，为当前处理线程临时设置 MDC，并在本次分派完成后恢复线程原有 MDC；不会把 Spring 事务跨线程传递。
- Micrometer/OTLP 使用 Spring Boot `management.*` 配置；Peach 配置只承担项目自身扩展。
- RocketMQ 链路传播仅在 `MqTraceContextPropagator` 与 Micrometer Tracing 同时存在时装配，quickstart 不引入 RocketMQ。
