# peach-auth

The SaaS authorization refactoring covers verified identity, platform and tenant membership, same-path record/field permissions, reliable provisioning, and persistent authorization revision recovery. See the [SaaS delivery guide](../docs/saas-auth-delivery.md) for configuration, seed generators, migration boundaries, and pending T01–T44 evidence. Services, compilation, tests, and CI were not run for this delivery; source delivery does not imply acceptance.

English | [中文](README.md)

## Purpose


`peach-auth` is the authentication and authorization domain. It manages users, roles, menus, resources, login state, route permissions, and user operation logs. It provides REST APIs, domain services, entity models, external OpenFeign clients, and a launch module.

## Submodules

| Submodule | Responsibility |
| --- | --- |
| `peach-auth-service` | Domain services for users, roles, menus, resources, permissions, and login |
| `peach-auth-rest` | REST APIs for login, users, roles, resources, menus, and routes |
| `peach-auth-launch` | Runtime application module |
| `peach-auth-common` | Shared auth-domain objects and utilities |
| `peach-auth-entity` | DO/DTO/QO/VO models |
| `peach-auth-external/peach-auth-openfeign-external` | OpenFeign clients for other services |
| `peach-auth-external/peach-auth-log-external` | `@UserOperLog` operation-log capability |

## Main Capabilities

- User, role, menu, and resource management.
- Login APIs and route permission lookup.
- Separation between internal REST APIs and external OpenFeign APIs.
- Operation-log annotation and log service.
- MyBatis DAO based persistence.

## Key Entrypoints

- Application: `peach-auth-launch/src/main/java/com/peach/auth/launch/PeachAuthServiceApplication.java`
- REST package: `peach-auth-rest/src/main/java/com/peach/auth/rest`
- Service interfaces: `peach-auth-service/src/main/java/com/peach/auth/service`
- Feign clients: `peach-auth-external/peach-auth-openfeign-external/src/main/java/com/peach/auth/openfeign`

## Verification

```bash
mvn -f "peach-auth/pom.xml" -DskipTests package
```

## Boundaries

- Gateway authentication filters are handled by `peach-gateway` and `peach-satoken`.
- Permission cache and session persistence depend on external Redis/Sa-Token configuration.
- Production environments must define password, token, audit, and rate-limit policies explicitly.


## Project conventions

- Backend documentation follows the current peach-cloud baseline: Java 21, Spring Boot 3.5.4, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0.
- Frontend documentation applies only to peach-cloud-front, which is a separate Vue 3 + Vite + TypeScript project and is not part of the Maven reactor.
- Source, scripts, SQL, and Markdown files must stay UTF-8 without BOM. Do not document generated output such as 	arget/, .flattened-pom.xml, dependency caches, or IDE files as source layout.
- Commands and examples must be verifiable against the current repository. Do not include real secrets, tokens, private keys, production passwords, signed URLs, or complete sensitive payloads.


## Scheduled log cleanup

Launch the existing entry point in IDEA with the normal `dev` (or `docker`) profile. Handlers, cleanup and command consumption reside in `peach-auth-service`, reusing existing log DAOs. Nacos `peach-auth.yml` manages initial job definitions, trusted audit proxies and OpenAPI settings. Nacos also manages scheduler infrastructure, the managed `scheduler` virtual-thread group, RocketMQ and Outbox. Local YAML retains only bootstrap, Nacos connection and import settings. Import centralized configuration before starting the service. Commands execute through the managed executor and Claim gate; the auth scheduler demo has been removed.

Task registration follows service startup automatically; inspect its definition and initial state in task management. Services and the control plane require the same reachable Nacos, Redis, MySQL Outbox and RocketMQ environment. Verify execution against live services.


## Automatic task registration

Services declare stable `jobCode` and `jobName` in `@PeachJob` and supply complete defaults through Nacos `peach.scheduler.executor.jobs[handlerName]`: schedule, time zone, misfire and concurrency policies, timeout, retries and parameters. The control plane validates the first definition and creates a draft task. Handlers without a declared task identity only register capabilities and refresh heartbeats. A declared identity without its default definition fails startup. Later heartbeats preserve administrator-maintained schedules, parameters and lifecycle or deleted states. Additional tasks may use the same Handler; initial tasks are always drafts enabled by administrators.

## Tenant management

The `/tenant` page uses `/auth/tenant` APIs for pagination, details, creation, editing, status changes and logical deletion. It uses existing administrator, menu, API and button grants without introducing a platform role.

Lifecycle: `PENDING → ACTIVE ↔ SUSPENDED → CLOSED`; pending tenants can also close directly. Only pending or closed tenants may be logically deleted. The current login tenant cannot be suspended, closed or deleted. Updates, transitions and deletion check the version. Organization/account provisioning is outside this feature.

Back up existing databases before applying the [tenant migration](../sql/migrations/20261121_tenant_management.sql). It preserves tenant identifiers and user/organization bindings, maps legacy `ENABLE` to `ACTIVE` and retains legacy columns for rollback. MySQL DDL cannot be transactionally rolled back. Unavailable tenants reject new logins/context switches and revoke matching sessions after commit. Administrators should sign in again to load the new menu/resource grants.

## Function Definition maintenance

`POST /auth/function/list` returns the authenticated tenant's complete function list, ordered by sequence and code, for tree construction. `/auth/resource/pageList` supports function code, resource type and a code/name `keyword` filter. IDs may be omitted when creating functions or resources; the server generates them.

Function codes are immutable after creation. Parents must belong to the same tenant, without cycles. Function deletion checks children, resources, menus, routes and authorization references. Authorized resources cannot be deleted or have their code/type changed. Function and resource maintenance uses transactions and function row locks; other modules writing related tables must still respect reference constraints.

Existing environments must run the [migration SQL](../sql/migrations/20261122_function_definition.sql) and sign in again. `FunctionDefinitionTest` covers service rules. With `PEACH_FUNCTION_DB_SMOKE=true`, `FunctionDefinitionDatabaseTest` reads datasource configuration from Nacos in memory, verifies the workflow against MySQL, and rolls back all test writes.

## Login audit and function categories

Provides independent-transaction login auditing and tenant-isolated read-only queries. Three Peach Scheduler jobs retain operation, authorization and login logs for six calendar months. Jobs are initially registered as drafts; administrators enable them after the index migration. The function tree contains a function-list root, System Settings, Log Audit, Files and Storage, and Scheduling. See [Login audit](docs/login-audit.en-US.md) for upgrades, cleanup policy, permissions and capture boundaries.

## Roles, routes and operation logs

The role workspace supports atomic function/resource grants, membership, default menus and calibration previews. Routes support combined filters. Operation logging maps tenant/organization and retries retained failed batches. See [administration workspace](docs/admin-workspace.en-US.md) for migration, activation and reliability boundaries.
