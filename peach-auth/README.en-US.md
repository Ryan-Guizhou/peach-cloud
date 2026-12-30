# peach-auth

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

## Function Definition maintenance

`POST /auth/function/list` returns the complete function list, ordered by sequence and code, for tree construction. `/auth/resource/pageList` supports function code, resource type and a code/name `keyword` filter. IDs may be omitted when creating functions or resources; the server generates them.

Function codes are immutable after creation. Parents must not form cycles. Function deletion checks children, resources, menus, routes and authorization references. Authorized resources cannot be deleted or have their code/type changed. Function and resource maintenance uses transactions and function row locks; other modules writing related tables must still respect reference constraints.

Existing environments must run the [migration SQL](../sql/migrations/20261122_function_definition.sql) and sign in again. `FunctionDefinitionTest` covers service rules. With `PEACH_FUNCTION_DB_SMOKE=true`, `FunctionDefinitionDatabaseTest` reads datasource configuration from Nacos in memory, verifies the workflow against MySQL, and rolls back all test writes.

## Login audit and function categories

Provides independent-transaction login auditing and organization-isolated read-only queries. Three Peach Scheduler jobs retain operation, authorization and login logs for six calendar months. Jobs are initially registered as drafts; administrators enable them after the index migration. The function tree contains a function-list root, System Settings, Log Audit, Files and Storage, and Scheduling. This section and Nacos `peach-auth.yml` define upgrade steps, cleanup policy, permissions, and capture boundaries.

## Roles, routes and operation logs

The role workspace supports atomic function/resource grants, membership, default menus and calibration previews. Routes support combined filters. Operation logging maps organization and retries retained failed batches. This section and Nacos `peach-auth.yml` define migration, activation, and reliability boundaries.

## Seeded administrator and resource authorization

Seeds include the `DEFAULT` organization, the `admin` account and an `RL0001` system management role in each organization. Full permissions are stored as function, resource and membership grants; login, gateway and management services do not bypass checks based on account names. Organization creation establishes administrator memberships and grants in the same transaction. Function/resource creation through management APIs adds effective grants to the seeded management roles. Definitions added directly through SQL must include their grants.

Users receive the union of their roles in the current organization. Functions control menus and routes, while frontend pages and buttons use database-configured button resources. The gateway matches HTTP methods and paths against API resource caches compiled from database grants. Business methods do not declare additional permission annotations or bind button permission codes. Services validate trusted callers through Same-Token and retain organization scope, target-object, resource-validity and transaction constraints. Queries expose related current-organization records regardless of creator. Organization directory and global function, menu, route and resource definitions are controlled by their management permissions. Users granted authorization-management API resources may delegate permissions; initially only `admin` receives complete management access.

New users receive server-generated IDs and current-organization membership, with no initial roles. Managers assign roles to enable business access. Organization codes, accounts and role codes remain immutable. Default/current organizations cannot be disabled or deleted. Deleting another organization logically retires its memberships, roles and grants while retaining accounts and business history. Account deletion, disabling or password reset ends its sessions.

The current development release initializes its complete schema and seeds through Flyway V1. After baseline changes, use a new empty development schema as described in the [database module](../peach-database/README.en-US.md). A checksum mismatch blocks startup; do not bypass it with repair or edited history. Back up data that must be retained and review its migration separately. Deploy auth, gateway and frontend changes and sign in again. The [manual incremental script](../sql/migrations/v1_administrator_authorization.sql) documents schema/grant differences, requires an existing `admin` account and preserves credentials and other users' grants. It does not replace Flyway validation or provide the current old-schema startup upgrade path. Credential/contact column widening uses MySQL DDL that commits separately.

Grants, definition changes and organization lifecycle changes refresh API caches after database commit. Cache failures are reported as failures although the database may already have committed. Restore the cache service and refresh permissions or sign in again; reload grant revisions before retrying role saves. The frontend Refresh Permissions action updates organizations, menus, routes and buttons; other online users use the same action or sign in again. Context switching validates effective target-organization membership. Disabled/deleted functions and resources do not contribute effective grants.

## Navigation and permission caches

The optional auth.login-config.warmup task loads public login settings from Setting and checks the cache. Captcha decisions query Setting directly.

Navigation definitions use the granted function set. Menu and route changes evict the scope after commit. Authorization remains independent.

Grant changes refresh affected users after commit. Disabling or deleting a user or changing a password schedules logout and cache cleanup. A refresh failure reaches the caller after the database has committed. Check and refresh affected permissions when Redis recovers.

## Sessions and login verification

Administrators create accounts. Public registration is disabled. The optional remember control stores only the account name. Pressing Enter or clicking Sign in opens the configured challenge when required and submits automatically after verification.

Each account has one active login across organizations and devices. Tabs sharing a session can stay open. With an existing session, valid credentials and captcha return LOGIN_CONFIRM_REQUIRED and data.confirmationId. Cancel without a request. To continue, resubmit the original /auth/login payload including the same encrypted password and captcha receipt with confirmationId within 60 seconds. The ID is single-use. Expiry returns LOGIN_CONFIRM_EXPIRED. A different active session requires fresh confirmation.

Failed sign-in counters use the user ID for unique matches and an account digest for unknown or ambiguous input. Session replacement preserves business caches. Profiles use the user ID and organization API grants use both the user ID and organization ID.

Auth uses a per-user Redisson lock, initializes the new session and replaces earlier tokens before returning the new token. Logout targets the requesting token. Old clients learn of invalidation through WebSocket or the next HTTP request. Switching organizations keeps the current token.

Apply migrations through V13 first, publish the Sa-Token and gateway allowlist changes from the deployment templates to Nacos, and update all Auth nodes using a shared Redis. Existing sessions are replaced on the next confirmed sign-in. See the [Guide](../docs/platform-settings-guide.md) for policy settings.

## Audit backlog

`peach.audit.backlog` counts queued records and the pending retry batch in this process. Shutdown attempts up to five more batches of 200 records, stopping on failure and logging the remaining count. An abrupt exit can lose unpersisted records.

The queue holds 10,000 records per process plus a separate retry batch. Enqueue waits up to 20 ms. If the queue remains full or the wait is interrupted, the request proceeds and that audit record is lost. The `peach.audit.not.enqueued` counter distinguishes `full` and `interrupted`. Warnings are limited to one per 30 seconds.
