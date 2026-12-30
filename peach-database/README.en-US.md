# Peach Database

[Chinese](README.md)

Shared MySQL initialization for JDBC applications. Flyway V1 reads the frozen SQL files in `src/main/resources/db/peach/baseline/`. Subsequent migrations live in `src/main/resources/db/peach/migration/`. The full scripts in `sql/` and the deployment directory describe a fresh installation.

[V11](src/main/resources/db/peach/migration/V11__presentation_translations.sql) adds Chinese and English resources for OpenAPI and audit logs. The settings service publishes the language snapshot after the upgrade. See the [Guide](../docs/platform-settings-guide.md).

V13 adds branding and copyright settings and their administration menu.

V14 adds Chinese and English messages for sign-in confirmation and expiry, preserves custom messages and requests publication of the updated bundle.

V15 creates PEACH_CACHE_INVALIDATION and PEACH_SETTING_PUBLICATION and drops the obsolete settings and storage revision tables. Stop old writers before migration and restart all consumers with the new snapshot contract.

V12 adds viewer, operations viewer and audit roles to existing active organizations and adds password change translations. Existing role codes and grants are preserved. No users are assigned. Confirm language publication in Settings after upgrading.

## Starting a development database

Keep the deployed V1 resources unchanged. Flyway applies `V2__setting_catalog.sql` for business parameters and dictionary options, then `V3__console_navigation.sql` for scheduler navigation and profile visibility. `V4__dashboard.sql` adds daily page views and separate reporting, organization and global API grants. `V5__system_monitor.sql` moves system monitoring to the top level and preserves its grants. `V6__monitor_sections.sql` splits monitoring into six child menus sharing the same grants. `V7__platform_translations.sql` loads the frontend, response, common, exception and validation texts so a fresh database serves a complete language bundle without extra manual scripts. `V8__query_indexes.sql` adds lookup indexes for instant upload hashes and notice content keys. `V9__login_settings.sql` adds the login settings page, grants, translations and per-organization storage catalog revisions. `V10__complete_platform_translations.sql` fills missing Chinese and English validation, business and login menu translations while preserving existing text, disabled entries and soft deletions. A fresh installation has 33 page routes and 282 active resources. Check for custom allocations of F0034, M0039 and RT0034 before upgrading.

Configure a new empty development schema using `utf8mb4` and start an application with its existing datasource settings. V1 creates the complete schema, 26 page routes, menus, function relationships, administrator grants and four-digit M/F/RT/RL codes. After removing tenant management and adding platform settings APIs, there are 264 resources, including console definitions and the retained platform-login-log and router-delete permissions. Four code rules and the issuance ledger are initialized; new databases have no historical code mapping table.

Login `OCCURRED_AT` is created as `VARCHAR(19)` using `yyyy-MM-dd HH:mm:ss`. V1 also includes cleanup indexes on operation logs `(CREATE_TIME, ID)` and authorization logs `(OPERAT_TIME, LOG_ID)`; login logs reuse their existing time index. Every table and column in the creation scripts has a `COMMENT`.

The seed comes only from repository system scripts executed against an isolated empty database, without copying business records. Existing development default-account contracts remain; change default credentials before exposing the environment. No credential values are documented here.

## Existing development databases

Existing databases with a matching V1 can migrate directly. Old development histories and temporary V2/V3 migrations are not supported in-place startup upgrade paths. To retain historical business data, bring an offline source copy to the required schema and transfer its data into a fresh schema initialized by the current V1, retaining the target's current migration history. Do not bypass validation by changing stored checksums, automatically cleaning, repairing or rebaselining. Repository edits do not rebuild existing databases. See the [Guide](../docs/platform-settings-guide.md).

Unversioned nonempty schemas, old BASELINE histories and applied histories lacking a successful JDBC V1 are rejected before migration. Flyway validates other histories and checksums. Migration failures block startup. MySQL DDL may commit implicitly; failed initialization can leave partial structures, so inspect the cause and use a new empty development schema.

A MySQL named lock serializes initialization across applications. Hikari `maximumPoolSize` must be at least 3. When no migrations are pending, restarts only validate versions without overwriting user edits. Automatic clean and repair are disabled.

## Maintaining the first version

Before a production release, individual `sql/` table scripts and the system seed may be adjusted when development-database rebuilding has explicitly been accepted. Then run from the repository root:

```bash
node scripts/verify-changes.mjs
```

The SQL synchronization script has been removed. Manually synchronize and review `sql/ALL_TABLE_CREATE.sql`, `deploy-pipline/init/mysql/schema/ALL_TABLE_CREATE.sql` and `deploy-pipline/init/mysql/data/INIT.sql` when changing table scripts or seeds, and check the V1 resources actually packaged by the database module. Manual scripts under `sql/migrations/` are not startup migrations; execute them explicitly only within the controlled offline transfer described in the corresponding Guide. V1 is frozen, and subsequent schema and system-data changes require new versioned migrations.

Administrators enable auth's three draft cleanup jobs after database initialization and Nacos configuration import; see Log retention. Initialization itself does not clean logs.

Verification entry points use JDK21 and isolated MySQL schemas to cover full initialization, references and API grants, four-digit allocation and exhaustion, repeated/concurrent startup, checksum/SQL failure protection, legacy-history rejection and Boot wiring. Integration tests only clean their own generated schemas.

Local verification can receive `PEACH_FLYWAY_JDBC_URL`, `PEACH_FLYWAY_USERNAME` and `PEACH_FLYWAY_PASSWORD` through a controlled process environment to use an existing MySQL server with isolated schemas. Do not place credentials in command arguments or repository files. The administrator-grant regression matches each organization's role grants to effective resource definitions and detects missing grants and resource-type mismatches.
