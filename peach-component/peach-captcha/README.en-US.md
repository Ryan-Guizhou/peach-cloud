# peach-captcha

English | [中文](README.md)

`peach-captcha` provides captcha generation, caching, validation and throttling extension points. Business modules depend only on `peach-captcha-starter`.

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-captcha-autoconfigure` | `CaptchaService`, cache implementations, configuration properties and auto-configuration |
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

**Dependency boundary:** `peach-captcha-starter` provides the shared API and Hutool required by the default captcha implementation; MEMORY mode needs no Redis. REDIS mode requires the application to add `peach-redis-tool-starter` and configure a reachable Redis instance.

The public entry is the auto-configured `CaptchaService`:

- `get(CaptchaVO)`: generate a captcha challenge
- `check(CaptchaVO)`: frontend first-pass validation, issuing a single-use receipt on success
- `verification(CaptchaVO)`: backend second-pass validation; the receipt is single-use

Defaults are `peach.captcha.cache-type=MEMORY` and `peach.captcha.service-type=BLOCKPUZZLE`. Cluster deployments must switch to `REDIS`; if no `RedisDao` bean is present, startup fails instead of silently falling back to in-memory cache.

## Configuration

All settings live under `peach.captcha` and are bound to the strongly typed `CaptchaProperties`. Only two deployment-level choices sit at the root; everything else is grouped by purpose:

| Property | Default | Description |
| --- | --- | --- |
| `enabled` | `true` | Whether to assemble the captcha capability; when disabled every request fails and the login chain still starts |
| `cache-type` | `MEMORY` | Challenge and receipt storage; clusters must use `REDIS` |
| `service-type` | `BLOCKPUZZLE` | Default captcha type; used only when the caller does not pass a type |
| `challenge-ttl` | `3m` | Challenge and receipt lifetime |
| `encrypt-coordinates` | `true` | AES-GCM encryption of coordinates/answers |
| `image.jigsaw` | empty | Slider image directory with `original` and `slidingBlock` subdirectories |
| `image.pic-click` | empty | Click-word background directory |
| `image.rotate` | empty | Rotate background directory |
| `watermark.text` | `PEACHSOFT` | Watermark text |
| `watermark.font` | `WenQuanZhengHei.ttf` | Font name or `/fonts` resource file name |
| `watermark.size` | `25` | Watermark font size |
| `click-word.font` / `size` / `style` | `WenQuanZhengHei.ttf` / `25` / `1` | Click-word font |
| `click-word.count` | `4` | Number of characters to click in order |
| `block-puzzle.slip-offset` | `5` | Allowed horizontal offset in pixels; vertical must match exactly |
| `block-puzzle.interference` | `0` | Interference strength 0/1/2 |
| `rate-limit.enabled` | `true` | Enable throttling |
| `rate-limit.get-per-minute` | `100` | Max `get` calls per client per minute |
| `rate-limit.check-per-minute` | `100` | Max `check` calls per client per minute |
| `rate-limit.verify-per-minute` | `100` | Max `verification` calls per client per minute |
| `rate-limit.failure-threshold` | `5` | Failed checks per minute before locking |
| `rate-limit.lock-duration` | `5m` | Lock duration after the threshold is reached |
| `memory-cache.max-entries` | `1000` | In-memory entry cap, MEMORY mode only |

```yaml
peach:
  captcha:
    cache-type: REDIS
    service-type: BLOCKPUZZLE
    challenge-ttl: 3m
    watermark:
      text: PEACHSOFT
    rate-limit:
      enabled: true
      get-per-minute: 60
```

## Calls

Protected actions use two checks: `get` returns the challenge and token, `check` validates the user's answer, then `verification` consumes `captchaVerification` before login or submit. Stop on any failure. A consumed captcha cannot be reused to probe another branch. `TEXT` with `MEMORY` only illustrates a single instance. Multiple instances need a shared challenge cache. Captcha does not replace authentication, authorization or rate limiting.

Runnable sample code is in `peach-captcha-quickstart` and covers success, a wrong answer, an expired token and a missing token. The helper that builds the correct answer is not for production clients.

## Boundaries

- Captcha does not replace login risk control, account lockout or device identification.
- Cluster deployments require cache semantics shared across instances; in-memory cache is not a production shared-cache guarantee.
- Never log plaintext captcha values, cache credentials or user-sensitive data.
- Successful-validation deletion, failure counts and throttling follow current implementation/configuration, not historical README assumptions.

## Login challenges

In the login flow, whether a captcha is required and which type is used come from the database quick codes `AUTH_LOGIN.CAPTCHA_ENABLED` and `AUTH_LOGIN.CAPTCHA_TYPE`; the platform settings page `F0034` is the only edit entry. The captcha component itself does not read the database and only generates or validates the type the caller passes in.

The two switches are not interchangeable:

| Switch | Scope | Effect when disabled |
| --- | --- | --- |
| `peach.captcha.enabled` | Component level, fixed at deploy time | Every captcha request fails; the login chain still starts, but login cannot complete if the database requires a captcha |
| `AUTH_LOGIN.CAPTCHA_ENABLED` | Business level, changeable at runtime | Login no longer requires a captcha; other captcha consumers are unaffected |

Auth assembles every supported type once through `LoginCaptchaService`, so a login policy can switch type at runtime without a restart. Supported type codes are defined once in `CaptchaTypeEnum` under `peach-common`, shared by auth and platform settings; adding a type only touches that enum. With `peach.captcha.enabled=false`, `LoginCaptchaService` is not assembled and the auto-configured rejecting implementation takes over, so the switch cannot be bypassed.

## Extension

To add a captcha type, implement `CaptchaService` (usually by extending `AbstractCacheService`), add a `CaptchaServiceProvider` implementation that declares the type code and constructs the service, then list its fully qualified name in `META-INF/services/com.peach.captcha.provider.CaptchaServiceProvider`. Cache implementations are a closed enum with no SPI extension point.

Set `peach.captcha.enabled=false` to disable the whole capability; the switch defaults to enabled.
