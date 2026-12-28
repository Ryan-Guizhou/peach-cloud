# peach-initialize

English | [中文](README.md)

`peach-initialize` organizes application-startup initialization handlers such as cache warm-up, required-resource checks and in-memory mapping initialization.

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-initialize-autoconfigure` | `InitializeHandler` contract, orchestration and auto-configuration |
| `peach-initialize-starter` | Business integration dependency entry point |
| `peach-initialize-quickstart` | Minimal handler-integration verification |

Business dependency:

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-initialize-starter</artifactId>
</dependency>
```

The public entry is a business `InitializeHandler` (or a lifecycle abstract class). Four auto-configured executors group handlers by `type()` and invoke `executeInitialize(ConfigurableApplicationContext)` in ascending `executeOrder`:

- `APP_INITIALIZING_BEAN`: `InitializingBean#afterPropertiesSet`
- `APP_POSTCONSTRUCT`: `@PostConstruct`
- `APP_EVENT_LISTENER`: `ApplicationStartedEvent`
- `APP_COMMAND_LINE_RUNNER`: `ApplicationRunner`

Runnable sample code is in `peach-initialize-quickstart` and registers handlers for the four phases above. `executeOrder` only orders handlers inside the same phase. The sample does not need external storage.

## Startup controls

```yaml
peach:
  initialize:
    enabled: true
    slow-task-threshold: 3s
    tasks:
      "[setting.login-config.warmup]":
        enabled: true
```

Use a unique `taskName()` per application context. The default is the Spring bean name. Equal orders are sorted by task name. The two bean callbacks run when their respective executor beans initialize. For late tasks, declare a concrete subclass of `AbstractAppStartedEventHandler` or `AbstractAppCommandLineHandler` so early executors can filter by type. A generic handler or a custom `type()` may require early instantiation.

For optional caches extend `AbstractCacheWarmupHandler`, implement `executeOrder()` and `warmUp()`, and invoke an injected cache proxy. Throw a runtime exception if the result is unusable. Warm-ups use the runner phase and default to `CONTINUE`. Existing handlers default to `FAIL_FAST`. A required task can allow startup after failure and still reject attempts to disable it. Disabling the module with required handlers or composite components prevents startup.

Use bracketed YAML keys for dotted task names. Changes apply on restart. The slow threshold only logs a warning. Inject `InitializeTaskExecutor` and call `results()` to inspect the current context's in-memory statuses, durations and error types. Each instance executes independently.

## Boundaries

- Initialization work must be bounded and must not wait forever or perform uncontrolled large jobs.
- Initialization is not a database migration mechanism.
- Multi-instance deployments must define duplicate execution, concurrency and idempotency semantics.
- Whether initialization failure blocks startup or degrades operation must follow the current handler contract and configuration.
