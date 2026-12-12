# Peach Database

[Chinese](README.md)

Shared MySQL initialization for JDBC applications. The project has not been released. This change consolidates the final log schema and complete comments into Flyway V1, which executes packaged `ALL_TABLE_CREATE.sql` and `INIT.sql` without replaying temporary development V2/V3 upgrades.

## Starting a development database

Configure a new empty development schema using `utf8mb4` and start an application with its existing datasource settings. V1 creates the complete schema, 26 page routes, menus, function relationships, administrator grants and four-digit M/F/RT/RL codes. After removing tenant management, there are 246 resources: 244 console definitions plus the retained platform-login-log and router-delete permissions. Four code rules and the issuance ledger are initialized; new databases have no historical code mapping table.

Login `OCCURRED_AT` is created as `VARCHAR(19)` using `yyyy-MM-dd HH:mm:ss`. V1 also includes cleanup indexes on operation logs `(CREATE_TIME, ID)` and authorization logs `(OPERAT_TIME, LOG_ID)`; login logs reuse their existing time index. Every table and column in the creation scripts has a `COMMENT`.

The seed comes only from repository system scripts executed against an isolated empty database, without copying business records. Existing development default-account contracts remain; change default credentials before exposing the environment. No credential values are documented here.

## Existing development databases

Reworking the unreleased V1 changes its checksum. Old development histories and temporary V2/V3 migrations are not supported upgrade paths. Back up useful data, configure a new empty schema and re-enter only reviewed development records. Do not bypass validation by changing stored checksums, automatically cleaning, repairing or rebaselining. Repository edits do not rebuild existing databases.

Unversioned nonempty schemas, old BASELINE histories and applied histories lacking a successful JDBC V1 are rejected before migration. Flyway validates other histories and checksums. Migration failures block startup. MySQL DDL may commit implicitly; failed initialization can leave partial structures, so inspect the cause and use a new empty development schema.

A MySQL named lock serializes initialization across applications. Hikari `maximumPoolSize` must be at least 3. When no migrations are pending, restarts only validate versions without overwriting user edits. Automatic clean and repair are disabled.

## Maintaining the first version

Before a production release, individual `sql/` table scripts and the system seed may be adjusted when development-database rebuilding has explicitly been accepted. Then run from the repository root:

```bash
node scripts/verify-changes.mjs
```

The SQL synchronization script has been removed. Manually synchronize and review `sql/ALL_TABLE_CREATE.sql`, `deploy-pipline/init/mysql/schema/ALL_TABLE_CREATE.sql` and `deploy-pipline/init/mysql/data/INIT.sql` when changing table scripts or seeds, and check the V1 resources actually packaged by the database module. Manual scripts under `sql/migrations/` are historical references rather than startup steps. Freeze V1 at the first production release; subsequent schema and system-data changes require new versioned migrations.

Administrators enable auth's three draft cleanup jobs after database initialization and Nacos configuration import; see Log retention. Initialization itself does not clean logs.

Verification entry points use JDK21 and isolated MySQL schemas to cover full initialization, references and API grants, four-digit allocation and exhaustion, repeated/concurrent startup, checksum/SQL failure protection, legacy-history rejection and Boot wiring. Integration tests only clean their own generated schemas.
