# peach-setting

English | [中文](README.md)

## Purpose

`peach-setting` is the system-setting domain. It manages platform-wide dictionaries, value sets, typed business parameters, localized resources and IP policies, plus announcements distributed within authorized organizations. It exposes OpenFeign APIs for other services.

## Submodules

| Submodule | Responsibility |
| --- | --- |
| `peach-setting-service` | Dictionary, value-set, notice, and localized-message services |
| `peach-setting-rest` | Internal REST management APIs |
| `peach-setting-launch` | Runtime application module |
| `peach-setting-entity` | DO/DTO/QO/VO models |
| `peach-setting-common` | Shared setting-domain objects |
| `peach-setting-openfeign-external` | External OpenFeign client |

## Key Entrypoints

- Application: `peach-setting-launch/src/main/java/com/peach/setting/launch/PeachSettingApplication.java`
- REST controllers: `peach-setting-rest/src/main/java/com/peach/setting/rest/internal`
- Service interfaces: `peach-setting-service/src/main/java/com/peach/setting/service`
- Feign client: `peach-setting-openfeign-external/src/main/java/com/peach/setting/openfeign`

## Boundaries

- Successful configuration writes publish the current version. A publication failure can follow a committed database change and remains pending for retry.
- Consumers must preserve the version boundary instead of retaining independent stale caches. The Vue frontend switches languages at runtime; announcement content is excluded from public language bundles.

## Troubleshooting

| Symptom | Checks | Resolution |
| --- | --- | --- |
| Dictionary query returns no data | Verify the platform-data migration, codes, enabled status, and query conditions | Check database data and request parameters |

## Verification

```bash
mvn -f "peach-setting/pom.xml" -DskipTests package
```


## Project conventions

- Backend documentation follows the current peach-cloud baseline: Java 21, Spring Boot 3.5.4, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0.
- Frontend documentation applies only to peach-cloud-front, which is a separate Vue 3 + Vite + TypeScript project and is not part of the Maven reactor.
- Source, scripts, SQL, and Markdown files must stay UTF-8 without BOM. Do not document generated output such as 	arget/, .flattened-pom.xml, dependency caches, or IDE files as source layout.
- Commands and examples must be verifiable against the current repository. Do not include real secrets, tokens, private keys, production passwords, signed URLs, or complete sensitive payloads.


## Scheduler integration demo

Launch the existing application entry point in IDEA with the normal `dev` (or `docker`) profile. Local application YAML retains startup and Nacos imports; Nacos manages scheduler settings, the managed `scheduler` virtual-thread group, RocketMQ, Outbox and task defaults. The service registers `settingSchedulerDemo`, sends heartbeats and consumes execution commands through the managed executor and Claim gate. The demo returns success without changing business data. Set `PEACH_SCHEDULER_DEMO_ENABLED=false` to disable the demo Handler; the execution-command consumer remains available for configuration compensation.

Task registration follows service startup automatically; inspect its definition and initial state in task management. Services and the control plane require the same reachable Nacos, Redis, MySQL Outbox and RocketMQ environment. Verify execution against live services.


## Automatic task registration

Services declare stable `jobCode` and `jobName` in `@PeachJob` and supply complete defaults through Nacos `peach.scheduler.executor.jobs[handlerName]`: schedule, time zone, misfire and concurrency policies, timeout, retries, parameters and initial state. The control plane validates the definition on first registration and creates the task. Missing metadata permits Handler registration and heartbeats only, without creating a placeholder draft. Later heartbeats preserve schedules, parameters and lifecycle or deleted states maintained by administrators. Additional tasks may use the same Handler. Initial state is managed centrally.

## Startup and cache warm-up

The launch module uses [peach-initialize](../peach-component/peach-initialize/README.en-US.md). The required `setting.snapshot.publish` task checks both snapshots before publishing. Failure is logged and the existing publication job can retry. Manual refresh still forces publication.

In the Setting Nacos configuration, `setting.login-config.warmup` defaults to enabled. Set `peach.setting.cache-warmup.dictionary-codes` and `peach.setting.cache-warmup.value-set-codes` to lists of frequently used platform codes. Both default to empty. The optional tasks are `setting.dictionary.warmup` and `setting.value-set.warmup`. The login task owns `AUTH_LOGIN_CONFIG`. Each list accepts up to 32 distinct codes and starts queries for up to five seconds. Queries returning more than 500 rows never populate a partial list. Warm-up failures leave normal reads available.

## Public settings and announcements

The value-set page includes typed business parameters; dictionary items and translation resources have dedicated tabs. Announcements provide cards, authorized audience selection, publication history, withdrawal and read statistics. IP policy supports IPv4/IPv6 literals and CIDR ranges. Login settings (`F0034`) manage the captcha switch and type, and brand settings (`F0035`) manage the logo, favicon, copyright and license number; both groups live in quick codes and are maintained through dedicated endpoints that the generic quick-code entry cannot modify. Brand parameters are anonymously readable, so the sign-in page can render the logo and footer before authentication.

Existing databases that must retain data require an offline transfer into a new current-V1 schema and a permission refresh. After automatic task registration, enable setting_publication_retry in task management to activate compensation. Development data may instead be reset in place after a verified backup and explicit authorization.

The settings connection pool retains default auto-commit semantics, while Spring transactions govern multi-step business writes. Do not disable auto-commit globally in the launch class: standalone JDBC consumption acknowledgements and result Outbox writes may otherwise roll back.

See the [Guide](../docs/platform-settings-guide.md).
