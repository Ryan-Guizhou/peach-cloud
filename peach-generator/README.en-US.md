# peach-generator

English | [中文](README.md)

Last updated: 2026-12-10
artifactId: `peach-generator`
Type: code-generation domain aggregate module

## Purpose

`peach-generator` is the aggregate module for the code-generation domain, split into common, entity, service, rest, and launch layers. On this branch only the launch wiring and a health endpoint are implemented; datasource management, metadata reading, templates and generation configuration, and code preview are not yet committed to this repository.

Provided today:

- A Spring Boot entry point that follows the repository `scanBasePackages = "com.peach"` convention.
- Its own Hikari datasource, `SqlSessionFactoryBean`, and transaction manager for the generator metadata database.
- The `GET /generator/health` endpoint.
- A REST-layer exception handler.

Not provided today:

- Datasource create, update, delete, or connection-test endpoints.
- Reading table, column, or index metadata.
- Template management, generation configuration, or code preview endpoints.
- Writing generated output to disk or into a target module.

Do not infer these capabilities from the module's presence. Check the current branch sources and POMs before integrating.

## Submodules

| Submodule | Responsibility | Current content |
| --- | --- | --- |
| `peach-generator-common` | Shared objects and constants | POM only |
| `peach-generator-entity` | Datasource, metadata, template, and config models | POM only |
| `peach-generator-service` | Metadata reading, template handling, generation logic | POM only |
| `peach-generator-rest` | Generator REST APIs | `GlobalExceptionHandler` |
| `peach-generator-launch` | Spring Boot launch module | Application, datasource properties, health endpoint |

## Key entry points

| Kind | Path |
| --- | --- |
| Application | `peach-generator-launch/src/main/java/com/peach/generator/launch/PeachGeneratorApplication.java` |
| Datasource properties | `peach-generator-launch/src/main/java/com/peach/generator/launch/datasource/DataSourceProperties.java` |
| Health endpoint | `peach-generator-launch/src/main/java/com/peach/generator/launch/health/HealthController.java` |
| Exception handling | `peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java` |
| Launch configuration | `peach-generator-launch/src/main/resources/application-dev.yml` |

## Startup and configuration

`peach-generator-launch` registers with Nacos through `@EnableDiscoveryClient` and imports `peach-common.yml`, `peach-openfeign.yml`, `peach-satoken.yml`, `peach-datasource.yml`, `peach-store.yml`, `peach-redis.yml`, `peach-knife4j.yml`, and `peach-generator.yml`. Local `application-*.yml` files keep only bootstrap and Nacos connection settings.

The datasource binds to `spring.datasource.hikari`. Keep credentials in Nacos or environment variables and out of the repository.

## Boundaries

- Grant the generator metadata database and any target database separately. Before connecting to production, confirm read-only permissions, network isolation, and audit policy.
- Generated code is only a starting point and still needs compilation, formatting, and review in its target module.
- Templates must not contain production secrets, real internal addresses, or business rules that cannot be published.
- Diff and back up existing files before overwriting them so hand-written logic is not lost.

## Verification

```bash
mvn -f "peach-generator/pom.xml" -DskipTests package -Pdevelopment
mvn -pl peach-generator/peach-generator-launch -am -Dspring-boot.run.profiles=dev spring-boot:run
```

## Troubleshooting

| Symptom | Check | Action |
| --- | --- | --- |
| Startup fails because the datasource is unbound | Whether Nacos imports `peach-datasource.yml` and whether `spring.datasource.hikari` is complete | Supply the connection settings, then confirm the Hikari property names |
| `/generator/health` returns 404 | Gateway route and whether `scanBasePackages` covers `com.peach.generator` | Check the Nacos route and the application scan range |
| Metadata reads return nothing | The metadata endpoints are not implemented on this branch | Do not debug database permissions first; confirm the implementation has been merged |

## Integration criteria for future templates

This module currently has no runnable generation templates. Follow the [method validation guide](../docs/jsr-validation-guide.md) for service parameter constraints on interfaces and `@Validated` on implementations, covering pagination, details, creation, updates and batch deletion. Use [duplicate submission guards](../peach-middleware/peach-redission/README.en-US.md) only with stable business keys when duplicate rejection is appropriate. Readers and writers must share a resource key through commit. Generated queries must enforce organization and object permissions.
