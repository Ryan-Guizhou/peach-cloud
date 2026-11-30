# Login audit and function navigation

## Scope and flow

The function tree has a Function List root and four categories: System Settings, Log Audit, Files and Storage, and Scheduling. Existing business codes, role grants and page URLs remain intact. Login snapshots add only directory ancestors of authorised leaves. The function-list root is not a clickable sidebar page. Workspace, Profile and Message Center remain shortcuts.

```mermaid
sequenceDiagram
    participant B as Browser
    participant F as LoginAuditFilter
    participant A as Existing authentication entry
    participant W as LoginLogWriter
    participant D as MySQL
    B->>F: Login/logout/captcha check
    F->>A: Start allowlisted audit context
    A-->>F: Authentication result and fixed reason code
    F->>W: Event without credentials
    W->>D: Commit independent REQUIRES_NEW transaction
    F-->>B: Original authentication result
```

Successful logins record confirmed user, tenant and organisation identities. Failed attempts do not trust tenant or organisation claims from the request. Unassigned events require platform audit permission. Successful captcha checks are omitted; failed checks are recorded. Only explicit logout is captured, without adding session-expiry or forced-logout events.

## APIs and permissions

- `POST /auth/loginLog/pageList`: `pageNum`, `pageSize` (maximum100), `scope` (`TENANT` or `UNASSIGNED`), `account` (exact full account), `result` (`SUCCESS`/`FAILED`), `eventType` (`LOGIN`/`LOGOUT`/`CAPTCHA`), exact `ipAddress`, `startTime`, and `endTime`.
- All time fields are strings in the fixed `yyyy-MM-dd HH:mm:ss` format, including response `occurredAt` and request `startTime` and `endTime`. The server validates real dates and formatting before string comparison. Defaults to the latest 7 days, with a maximum 90-day query range. Lists and details exclude records outside retention.
- `GET /auth/loginLog/selectById?logId=...`: rechecks ownership; knowing an ID does not permit cross-tenant access.
- `loginLog:view` permits current-tenant access. `loginLog:platform` additionally permits unassigned events, without granting access to other tenants. Gateway grants for the two API resources remain necessary.
- No log creation, update, manual deletion or export API is exposed.

The database stores a masked account and a digest for exact matching. The digest is excluded from responses. Account, User-Agent and source address handling is bounded; only browser/OS categories are retained. Passwords, tokens, captcha answers, raw request bodies and raw User-Agent values are never part of audit records. A valid server MDC traceId is reused; otherwise a request ID is generated and placed in MDC for this request, restoring the previous context afterwards.

## Configuration and operations

```yaml
peach:
  auth:
    login-audit:
      trusted-proxies: []
```

By default, only the direct peer address is recorded. To trust `X-Forwarded-For`, explicitly configure exact gateway peer IPs in `trusted-proxies`. Trusted hops are removed from right to left until the first untrusted hop; arbitrary client-supplied leftmost addresses are not accepted. Without this configuration, the recorded address may be the gateway rather than the user's public IP.

Operation, authorization and login logs have a fixed retention period of six calendar months, rather than 180 days. Each run fixes its cutoff at the application server's current local time minus six months, truncated to seconds. It physically deletes only records strictly before that cutoff. Login queries use the same retention policy; individual query ranges remain limited to 90 days. The old `peach.auth.login-audit.retention-days` and `cleanup-cron` settings have been removed and no longer apply; remove these obsolete entries from configuration management before upgrading.

| Handler | Job code | Initial schedule (Asia/Shanghai) | Table |
| --- | --- | --- | --- |
| `operationLogRetention` | `auth_operation_log_retention` | Daily 03:00 | `USER_OPER_LOG` |
| `authorizationLogRetention` | `auth_authorization_log_retention` | Daily 03:10 | `PEACH_AUTH_LOG` |
| `loginLogRetention` | `auth_login_log_retention` | Daily 03:20 | `PEACH_LOGIN_LOG` |

Initial definitions come from Nacos `peach-auth.yml` and register as `DRAFT`. Heartbeats preserve administrator settings. Initial policies use `SKIP` misfires, `DISALLOW` concurrency, a 60-second execution timeout and one attempt. Authorized administrators enable jobs after database initialization and configuration import. Failed runs may be triggered again or retried at the next schedule. Handlers fix the log type and retention period, ignoring external parameters, with no extra HTTP deletion API. The production consumer retains its existing group, delegates through Claim/Lease and result reporting, and is disabled by `peach.scheduler.enabled=false`.

Each job executes one `DELETE FROM fixed_log_table WHERE time_column < #{cutoff}`, deleting all matching rows without `LIMIT`, ordering or loops. Comparing the indexed time column directly with a fixed-format cutoff string allows use of its time index. Each deletion uses an independent `REQUIRES_NEW` transaction with 30-second transaction and statement timeouts. Failures roll back the whole deletion. An already interrupted thread does not start SQL; in-flight JDBC cancellation still depends on the driver and database. Large backlogs may hold locks longer and generate substantial undo/redo, so schedule cleanup off peak. Repeated cleanup preserves records at or after the cutoff; different job definitions are not mutually exclusive.

Summary logs contain deleted counts, cutoff and log type, without log contents, identities or database exception text. Database failures return `RETENTION_FAILED` and interruptions return `INTERRUPTED`, visible in scheduler execution records. Success means the DELETE and its transaction committed successfully.

All three log types use string time columns written as `yyyy-MM-dd HH:mm:ss`. New indexes cover operation and authorization time plus primary key; login logs reuse `(OCCURRED_AT, LOG_ID)`. SQL compares time strings directly without validating historical formats. Inspect historical data quality, execution plans, disk capacity and lock waits before enabling jobs. All auth instances must use a timezone consistent with log writing; the schedule timezone controls trigger times only.

Audit storage failures emit ERROR without changing the authentication result. There is no durable compensation queue, so events can be lost during storage outages. Requests rejected by the gateway before reaching auth are outside this filter's coverage.

## Upgrade and verification

The project has not been released. The final schema is consolidated into shared Flyway V1 for a new empty development schema. The former development V1 checksum has changed: back up useful data and configure a fresh schema. There is no automatic in-place upgrade, clean, repair or stored-checksum rewrite. See [Database initialization](../../peach-database/README.en-US.md). Scripts under `sql/migrations/` are historical references, not startup steps. MySQL DDL may commit implicitly; inspect actual schema and history after failure rather than assuming atomic rollback.

V1 directly creates login `OCCURRED_AT VARCHAR(19)` using `yyyy-MM-dd HH:mm:ss` and includes operation and authorization time indexes. Temporary development V2/V3 changes are consolidated into V1 and no longer run separately. Existing databases are neither converted nor cleaned automatically. Import `deploy/nacos/config/peach-auth.yml` into the target Nacos before starting the new auth version, inspect draft jobs, then enable cleanup. Both repository Nacos templates are kept in sync; repository edits do not publish to a running Nacos server.

V1 system seeds include login-log resources and default administrator grants. Unassigned-event platform access is initialized only for the default platform tenant/organisation's system administrator. Other auditors require explicit grants through the existing authorization workflow.

Restart auth after updating, then sign out and back in to obtain refreshed menus, routes and permission snapshots. Browser logout calls the server first and retains the session for retry if that request fails.

Regression entry points: `LoginAuditTest`, `LoginAuditAuthenticationTest`, and `LoginMenuHierarchyTest`. Set `PEACH_LOGIN_AUDIT_DB_SMOKE=true` to enable `LoginAuditDatabaseTest`. The database test verifies independent transactions and rolled-back cleanup, then removes test records. After building the frontend, run `python scripts/login-audit-smoke.py` (Chrome and Python `websocket-client`) to exercise the UI using local API fixtures.

Handlers and cleanup logic reside in `peach-auth-service`. Deletion SQL is maintained in the existing `UserOperLogDao`, `AuthLogDao` and `LoginLogDao` XML files, without a dedicated retention DAO.

## Excluded work

System logs are deferred to a future Loki integration; no placeholder page is added. Existing password verification remains unchanged as requested. Audit records describe the current authentication result and do not demonstrate that password verification has been corrected.
