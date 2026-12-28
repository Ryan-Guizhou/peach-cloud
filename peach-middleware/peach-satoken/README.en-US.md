# peach-satoken

English | [中文](README.md)

`peach-satoken` packages Peach Cloud's Sa-Token Web and internal Same-Token integration. Business services use `peach-satoken-starter` as the shared authentication foundation.

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-satoken-autoconfigure` | Sa-Token Web/Same-Token configuration and auto-configuration |
| `peach-satoken-starter` | Business integration dependency entry point |

```mermaid
flowchart LR
    App[Business Service] --> Starter[peach-satoken-starter]
    Starter --> Auto[peach-satoken-autoconfigure]
    Auto --> SaToken[Sa-Token Web]
```

## Redis session search with bounded SCAN (Issue #57)

`PeachSaTokenDao#searchData` replaces blocking Redis `KEYS` with automatically closed SCAN cursors; Redis Cluster enumerates all master nodes. Results are sorted and paginated (`sortType=true` ascending, false descending). `peach.satoken.dao.search-max-matches` defaults to `50000`, and exceeding the limit fails explicitly rather than returning a truncated session list; `size=-1` still requests all matches subject to that safety limit. This scans the keyspace and should be rate-limited to administrative workflows or replaced by a dedicated index at scale.

Real Redis 7.2 tests cover standalone ordering, paging, TTL and limit failures plus Sentinel/Cluster/TLS search. Existing keys, SaSession JSON and DAO writes remain unchanged. SCAN is not a consistent snapshot; mixed-version rolling session acceptance is still outstanding.

## Same-Token

Business services depend only on `peach-satoken-starter`. Do not add the upstream Sa-Token starters beside it. In a servlet application, auto-configuration registers the interceptor when `peach.satoken.same-token.enabled=true` (the default). Public endpoints are skipped; every other request calls `SaSameUtil.checkCurrentRequestToken()`. Public endpoints come from `peach.satoken.user-context.public-endpoints`, and `peach.satoken.same-token.exclude-path-patterns` can exclude more paths.

The gateway injects the Same-Token. The `peach-openfeign-starter` interceptor forwards the current request header when present and otherwise creates a token. Do not add a second Feign or MVC interceptor. Shared settings are in `deploy/nacos/config/peach-satoken.yml` under `sa-token.check-same-token`. Same-Token constrains the internal caller. It is not business authorization. Do not log tokens.

When the shared Same-Token expires, the gateway and business services use an atomic Redis write to select its successor. Concurrent requests reuse the stored value. Custom stores or templates must provide their own cross-instance consistency.

The reactive gateway does not use this servlet auto-configuration.

## Boundaries

- Login and user role/organization/permission data remain owned by the authentication domain; the starter is not the permission-data source of truth.
- Same-Token constrains internal service-call identity and does not replace business API authorization.
- Tokens, Same-Token values, passwords and sensitive authentication payloads must not enter logs or examples.
- Gateway and business-service responsibilities remain separate: ingress authentication/coarse filtering and final business authorization cannot replace one another.
- Sa-Token must run inside a Web request context. QuickStart tests use MockMvc + `RANDOM_PORT`; do not call `StpUtil` without a Web context.

Servlet auto-configuration localizes normal and exception outputs using published resources while preserving Response business codes. See the [Guide](../../docs/platform-settings-guide.md).
