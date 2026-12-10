# Gateway rate limiting

English | [中文](gateway-limit-guide.md)

Routes, filter order, Sa-Token, and risk-control configuration are in the [gateway README](../peach-gateway/README.en-US.md). This guide covers rate-limit algorithms, identity, Lua, failure policy, and verification. Load-test scripts, the Grafana dashboard, Prometheus rules, and the result template are in `../peach-gateway/docs/performance`.

## 1. Scope

Gateway rate limiting is implemented in peach-gateway-core with a Spring Cloud Gateway GlobalFilter, reactive Lettuce Redis, and Redis Lua scripts.

Six algorithms are supported:

| Algorithm | Behavior | Fit | Trade-off |
| --- | --- | --- | --- |
| FIXED_WINDOW | Counts inside a fixed time slice | Ordinary quotas and statistical limits | Simple and low memory; the window boundary can allow a double burst |
| SLIDING_WINDOW_LOG | Stores each request time inside the window | Login, captcha, payment, and other low or medium traffic that needs an exact window | Smooth at the boundary and precise; each request writes a ZSET, so memory and Redis cost are higher |
| SLIDING_WINDOW_COUNTER | Current-window count plus a weighted previous window | High-throughput ordinary APIs | Fixed memory and low overhead; the weighted estimate is an approximation |
| TOKEN_BUCKET | Refills tokens at a rate and allows a bounded burst | General APIs that may burst | Average rate and burst capacity are independent |
| LEAKY_BUCKET | Consumes water at the leak rate and rejects overflow | Entrances that should limit bursts and control average traffic | The current implementation polices: overflow is rejected and no wait queue is created |
| GCRA | Controls rate and burst with a theoretical arrival time | High concurrency, low state, and a smooth rate | One TAT value per key; parameters must be read as rate and burst |

Each rule chooses its own algorithm. There is no single global algorithm.

Six scopes are supported:

| Scope | Redis identity | Meaning |
| --- | --- | --- |
| GLOBAL | Rule ID | Every request that matches the rule shares one quota |
| IP | Client IP | One IP shares one quota |
| URI | HTTP method + URI or match pattern | One endpoint shares one quota |
| IP_URI | IP + method + URI or match pattern | Each IP has its own quota for each endpoint |
| TENANT | tenantId from the Token Session | One tenant shares one quota across endpoints |
| TENANT_URI | tenantId + method + URI or match pattern | Each tenant has its own quota for each endpoint |

A rule may also set methods, paths, and route-ids. Values inside one selector list are OR. Different selectors are AND.

## 2. Request path

The rate-limit filter's place in the full chain is in the gateway README. When no quota rule matches, IP and tenant allowlists and denylists still run. Public login endpoints skip tenant rules and tenant lists, so a login request without a token is not turned into 401.

```mermaid
flowchart TD
    E[Rate limit filter] --> F[Resolve trusted client IP]
    F --> G{IP denylist}
    G -->|Hit| H[HTTP 403]
    G -->|Miss| I{Public endpoint}
    I -->|Yes| J[Skip tenant rules and tenant lists]
    I -->|No| K{Tenant denylist or allowlist}
    J --> L{Quota rules}
    K -->|Denylist| H
    K -->|Allowlist| M[Forward]
    K -->|Neither| L
    L -->|None| M
    L -->|Over per-request cap| N[Unavailable then failure-mode]
    L -->|Within cap| O[Execute Lua by priority]
    O --> P{Allowed}
    P -->|Yes| Q[Continue to Same-Token and the route]
    P -->|No| S[HTTP 429]
```

Execution constraints:

1. Rules run in ascending priority.
2. The first rejecting rule short-circuits. Later rules do not run.
3. Rules run in sequence and do not form a transaction across Redis keys. Quota already consumed by an earlier rule is not rolled back.
4. When every rule allows the request, response headers describe the matched rule with the lowest remaining-quota ratio. A rejection describes the rejecting rule.
5. Rules and allowlists or denylists are replaced by an immutable snapshot. A failed refresh keeps the previous valid snapshot.

## 3. Tenant identity and IP safety

### Tenant context

Tenant limits read only the current Sa-Token Token Session:

- After login, the authentication service writes tenantId, orgId, and the context version for that token. Login sets Sa-Token `isShare=false` and `isConcurrent=true`, overriding the global `sa-token.is-share: true`, so each login receives its own token. Devices do not share one Token Session and overwrite each other's tenant context.
- A tenant-switch call updates the Token Session of the current token.
- The gateway looks up that Token Session with the request token. The lookup runs on boundedElastic so it does not block the Netty event loop.
- A missing Token Session is not created on read.
- `X-Tenant-Id` and other client headers are not read. A user-wide context hash keyed by userId is not a rate-limit identity.

`require-tenant-context` defaults to true. If a tenant rule matches and the current Token Session has no tenant ID, the request returns 401. The tenant rule is not skipped silently. When the flag is false, only tenant rules that lack a tenant context are skipped. Other matching rules still run.

### Client IP

- If the TCP peer is not in `trusted-proxies`, `X-Forwarded-For` is ignored and the TCP peer address is used.
- If the TCP peer is a trusted proxy, `X-Forwarded-For` is parsed from right to left, trusted proxies are skipped, and the first untrusted hop is used.
- An illegal or overly long forwarding chain falls back to the TCP peer address.
- A forged forwarding header cannot switch the IP rate-limit key.

`trusted-proxies` accepts IPv4, IPv6, and CIDR, for example `10.20.0.0/16` and `2001:db8:1234::/48`.

## 4. Configuration

The prefix is `peach.gateway.rate-limit`. Runtime configuration belongs in Nacos `peach-gateway.yml`. The repository examples leave rate limiting disabled, and the sample rules are disabled, so unevaluated capacity does not change existing traffic.

### Minimal enabled example

```yaml
peach:
  gateway:
    rate-limit:
      enabled: true
      failure-mode: fail-closed
      require-tenant-context: true
      max-matched-rules-per-request: 32
      trusted-proxies:
        - 10.20.0.0/16
      allowlist-ips: []
      allowlist-tenants: []
      denylist-ips: []
      denylist-tenants: []
      rules:
        - id: global-api
          enabled: true
          scope: GLOBAL
          algorithm: TOKEN_BUCKET
          priority: 10
          methods: [GET, POST, PUT, PATCH, DELETE]
          paths: [/api/**]
          replenish-rate: 1000
          burst-capacity: 2000
          cost: 1
        - id: login-ip
          enabled: true
          scope: IP
          algorithm: SLIDING_WINDOW_LOG
          priority: 20
          methods: [POST]
          paths: [/api/auth/login]
          limit: 10
          window: 60s
          cost: 1
        - id: tenant-api
          enabled: true
          scope: TENANT
          algorithm: GCRA
          priority: 30
          methods: [GET, POST, PUT, PATCH, DELETE]
          paths: [/api/orders/**]
          replenish-rate: 100
          burst-capacity: 200
          cost: 1
```

### Rule properties

| Property | Type | Default | Algorithm / meaning |
| --- | --- | --- | --- |
| id | String | required | Globally unique rule ID, 1-64 letters, digits, dots, underscores, or hyphens |
| enabled | Boolean | true | Whether the rule is enabled |
| scope | Enum | required | One of the six scopes |
| algorithm | Enum | TOKEN_BUCKET | One of the six algorithms |
| priority | Integer | 100 | Smaller values run first |
| methods | List | empty | HTTP methods; empty means all, and ANY / * are accepted |
| paths | List | empty | Ant-style URI patterns; empty means every path |
| route-ids | List | empty | Gateway route IDs; empty means every route |
| limit | Integer | 100 | Fixed-window and sliding-window cap |
| window | Duration | 1s | Fixed-window and sliding-window length |
| replenish-rate | Double | 100 | Token-bucket and GCRA refill or release rate per second |
| burst-capacity | Integer | 100 | Token-bucket, leaky-bucket, and GCRA capacity |
| leak-rate | Double | 100 | Leaky-bucket leak rate per second |
| cost | Integer | 1 | Quota consumed by one request; must be positive and within the capacity or cap |

### Allowlists and denylists

- `allowlist-ips` and `allowlist-tenants` bypass every rate-limit rule.
- `denylist-ips` and `denylist-tenants` return 403.
- A denylist match wins over an allowlist match.
- Nacos refreshes these lists. `GatewayIpWhitelistGlobalFilter` and `GatewayRiskControlGlobalFilter` keep their existing access-control behavior.

## 5. Lua script sources

Scripts live in `peach-gateway-core/src/main/resources/ratelimit/lua/`, one file per algorithm.

Priority:

1. The algorithm URL in `scripts.remote-urls`.
2. `scripts.remote-base-url` plus the algorithm file name.
3. The classpath file at `scripts.local-location` when that algorithm has no remote URL.

A configured remote URL that fails to download or fails SHA-256 verification raises an error. It does not fall back to the local script. `remote-base-url` loads all six algorithm scripts, so each algorithm needs its own SHA-256. To host only some algorithms, set `remote-urls` for those algorithms and leave the others on local scripts. A load failure at first startup prevents rate limiting from running an unknown script. A failed refresh keeps the previous complete script snapshot. If rate limiting is off at startup and later enabled through Nacos, quota checks stay unavailable until all six scripts have loaded. The HTTP result is in section 6. IP and tenant denylists and allowlists still run. A load failure is logged. After the remote address or checksum is fixed, a later Nacos refresh loads the scripts again.

Remote OSS example:

```yaml
scripts:
  remote-base-url: https://cdn.example.com/peach/rate-limit/lua/
  require-remote-checksum: true
  require-https: true
  allowed-remote-hosts:
    - cdn.example.com
  allowed-remote-cidrs: []
  allowed-remote-ports: [443]
  expected-sha256:
    fixed-window: <sha256>
    sliding-window-log: <sha256>
    sliding-window-counter: <sha256>
    token-bucket: <sha256>
    leaky-bucket: <sha256>
    gcra: <sha256>
```

`remote-urls` can also give one algorithm a presigned URL. The remote address must match an exact host in `allowed-remote-hosts` (no wildcards), and the port must appear in `allowed-remote-ports`. Production requires HTTPS by default. Turn `require-https` off and authorize the port only in a controlled development environment. The loader resolves every IPv4 and IPv6 address of the host and checks each one. It rejects loopback, link-local, private, unspecified, multicast, reserved, and cloud-metadata addresses. If the OSS endpoint is on a private network, `allowed-remote-cidrs` must authorize the concrete RFC1918 or IPv6 ULA range. An IPv4 prefix must not be wider than /8, and an IPv6 prefix must not be wider than /7. `0.0.0.0/0` and similarly broad grants are rejected. Loopback, link-local, unspecified, multicast, reserved, and cloud-metadata addresses stay rejected and cannot be allowed by CIDR. The connection is pinned to a verified resolved address, and HTTP redirects are disabled, so a later DNS lookup cannot move the target.

Lua is checked against a restricted execution contract, not a general Lua parser. The script may use `KEYS[1]` directly as the Redis key. It may not alias `KEYS`, use a dynamic index, treat ARGV or another value as a key, issue a dynamic Redis command, alias the Redis client, or touch `os`, `io`, `debug`, or `package`. Redis commands must come from the allowlist of the current rate-limit script. A script that cannot be shown to meet the contract is rejected. The target Redis Cluster still has to be tested. Static contract checks do not replace a cluster integration test.

`local-location` may use `classpath:` or `file:`. A `file:` resource is not reloaded by a file watcher. After the file on disk changes, publish the Nacos script configuration again or restart the gateway. That directory should be read-only for the gateway user.

## 6. Responses and failure policy

A successful request returns:

| Header | Meaning |
| --- | --- |
| RateLimit-Limit | Quota cap of the rule described by the headers |
| RateLimit-Remaining | Remaining quota |
| RateLimit-Reset | Seconds until the quota recovers or the window resets |

An over-limit request returns HTTP 429 and adds `Retry-After` in seconds. `GatewayFilterSupport` builds the unified JSON error body.

When Redis or the rate-limit executor is unavailable:

- FAIL_OPEN records a metric and a WARN log, then forwards the request.
- FAIL_CLOSED records a metric and an ERROR log, then returns HTTP 503.
- A missing required tenant context always returns 401. The Redis failure policy does not change that.
- When rate limiting is enabled dynamically and the scripts are not all loaded, the quota algorithm reports the service unavailable and follows `failure-mode`: FAIL_CLOSED returns 503 and FAIL_OPEN forwards the request. A `scripts-not-ready` metric is recorded. IP and tenant allowlists and denylists still run. Quota checks start after the scripts load.

## 7. Nacos refresh and metrics

- After ConfigurationProperties rebinds on `EnvironmentChangeEvent`, `RateLimitRuleRegistry` validates and atomically publishes a runtime snapshot when `RefreshScopeRefreshedEvent` arrives. A failed refresh keeps the previous valid snapshot.
- `RateLimitScriptLoader` records script configuration changes on `EnvironmentChangeEvent` and loads scripts asynchronously after `RefreshScopeRefreshedEvent`.
- A script snapshot is replaced as a whole. A failed load keeps the previous complete snapshot. Reload reports whether a snapshot was published. A successful publish updates the readiness gauge. An older reload superseded by a newer configuration does not report success.
- Metric names:
  - `peach.gateway.rate.limit.requests`
  - `peach.gateway.rate.limit.execution`
- Tags are only scope, algorithm, and outcome. They do not include IP, tenant, user, URI, or rule ID.

## 8. Redis Cluster and hot keys

Every Lua script touches only `KEYS[1]`, so a Redis Cluster command stays in one slot. The fixed window stores the window ID and the count in one hash key. The script does not concatenate a second Redis key.

The key prefix is `peach:gateway:rate-limit:v2:`. IP, tenant, and URI identities are SHA-256, so the raw identity is not written into the Redis key and the key length stays bounded.

A strict global limit naturally shares one hot key. When scale-out is required and a different quota meaning is acceptable, partition by tenant, IP, or URI. After the global key is sharded, the result is no longer one exact global limit.

## 9. Tests and verification

Gateway Core tests cover:

- Trusted proxy chains and forged forwarding headers.
- Multi-rule priority, reject short-circuit, missing tenant context, and allowlist bypass.
- 429 headers, FAIL_OPEN, and FAIL_CLOSED.
- Remote OSS first, local script source, SHA-256, and no local fallback after a remote failure.
- All six algorithms against a real Redis started by Testcontainers.
- Two independent Lettuce clients sharing one Redis quota concurrently.

The build command is in the gateway README. Testcontainers integration tests need Docker. Load tests and the manual Redis Cluster, Sentinel, and TLS checks use the scripts and `result-template.md` under `../peach-gateway/docs/performance`. Do not invent a pass threshold before the target environment has a baseline.
