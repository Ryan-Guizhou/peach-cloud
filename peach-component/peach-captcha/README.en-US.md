# peach-captcha

English | [中文](README.md)

`peach-captcha` provides captcha generation, caching, validation and throttling extension points. Business modules depend only on `peach-captcha-starter`.

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-captcha-autoconfigure` | `CaptchaService`, cache/providers, configuration and auto-configuration |
| `peach-captcha-starter` | Business integration dependency entry point |
| `peach-captcha-quickstart` | Minimal runnable integration verification |

```mermaid
flowchart LR
    App[Business Service] --> Starter[peach-captcha-starter]
    Starter --> Auto[peach-captcha-autoconfigure]
    Quick[peach-captcha-quickstart] --> Starter
    Auto --> Service[CaptchaService]
    Service --> Cache[CaptchaCacheService]
```

## Integration

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-captcha-starter</artifactId>
</dependency>
```

**Dependency boundary:** `peach-captcha-starter` provides the shared API and Hutool required by the default captcha implementation; MEMORY mode needs no Redis. REDIS mode requires the application to add `peach-redis-tool-starter` and configure a reachable Redis instance. A missing Redis Bean must not be treated as a working shared cache.

The public entry is the auto-configured `CaptchaService`:

- `get(CaptchaVO)`: generate a captcha
- `check(CaptchaVO)`: frontend first-pass validation
- `verification(CaptchaVO)`: backend second-pass validation; the token is single-use

Defaults are `peach.captcha.cache-type=MEMORY` and `peach.captcha.service-type=BLOCKPUZZLE`. Shared cache in a cluster requires `REDIS` plus your own Redis setup.

## Calls

Protected actions use two checks: `get` returns the challenge and token, `check` validates the user's answer, then `verification` consumes `captchaVerification` before login or submit. Stop on any failure. A consumed captcha cannot be reused to probe another branch. `TEXT` with `MEMORY` only illustrates a single instance. Multiple instances need a shared challenge cache. Captcha does not replace authentication, authorization or rate limiting.

Runnable sample code is in `peach-captcha-quickstart` and covers success, a wrong answer, an expired token and a missing token. The helper that builds the correct answer is not for production clients.

## Boundaries

- Captcha does not replace login risk control, account lockout or device identification.
- Cluster deployments require cache semantics shared across instances; in-memory cache is not a production shared-cache guarantee.
- Never log plaintext captcha values, cache credentials or user-sensitive data.
- Successful-validation deletion, failure counts and throttling follow current implementation/configuration, not historical README assumptions.

## Login challenges

Auth selects `BLOCKPUZZLE` or `CLICKWORD` from the login policy. To use multiple types, pass the properties, application cache and registered type to `CaptchaServiceAutoconfigure.createService`. The starter still supplies a single configured service by default. The two types use independent challenge and receipt keys. Receipts are single-use.
