# peach-email

English | [中文](README.md)

`peach-email` standardizes mail models, SMTP transport, provider routing, templates, retry and idempotency extensions. Business modules integrate through `peach-email-starter`.

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-email-autoconfigure` | Public APIs, SMTP/template/retry/idempotency implementations and auto-configuration |
| `peach-email-starter` | Business integration dependency entry point |
| `peach-email-quickstart` | Minimal bootstrap and provider-configuration verification |

```mermaid
flowchart LR
    App[Business Service] --> Starter[peach-email-starter]
    Starter --> Auto[peach-email-autoconfigure]
    Quick[peach-email-quickstart] --> Starter
    Auto --> Registrar[EmailProviderRegistrar]
    Registrar --> Enum[MailProviderEnum]
    Auto --> Send[MailClient]
    Send --> Router[ProviderRouter]
    Router --> Transport[SmtpTransport]
```

## Integration

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-email-starter</artifactId>
</dependency>
```

**Starter runtime dependencies:** `peach-email-starter` explicitly provides Jakarta Mail, FreeMarker and Commons Lang. Optional entries in AutoConfigure describe compile-time adapters rather than permission for the Starter to omit classes required by default SMTP and template behavior.

Supply provider credentials through environment variables, configuration services or secret management.

### Configuration

When `peach.email.default-provider` is absent, QQ Mail is used. Host, port and encryption are filled from built-in metadata when not set explicitly; the username and authorization code must be supplied by the deployment environment.

```yaml
peach:
  email:
    default-provider: qq
    providers:
      qq:
        provider: qq
        username: ${PEACH_EMAIL_USERNAME}
        password: ${PEACH_EMAIL_AUTH_CODE}
        from: ${PEACH_EMAIL_USERNAME}
      work:
        provider: ali
        username: ${PEACH_EMAIL_ALI_USERNAME}
        password: ${PEACH_EMAIL_ALI_AUTH_CODE}
        priority: 0
```

Keys under `providers` are aliases; `provider` binds built-in metadata: `qq`, `ali`, `163`, `126`, `gmail`, `custom`. Without `provider`, the alias is matched by name; if that fails, `host` must be set explicitly.

Only entries with both `username` and `password` are registered as send candidates. Entries missing credentials are logged and skipped so they cannot join failover; when none are usable the application still starts and sending returns `PERMANENT_BEFORE_SEND`.

QQ, 163, 126 and Gmail all require an app-specific authorization code, not the login password.

### Calls

Inject `MailClient` and `TemplateManager`. Rendering and sending are separate steps, and the template id comes from a controlled mapping. Build an `EmailMessage` with a stable `idempotencyKey`, then call `sendAuto`. If `SendResult` is not successful, propagate `failureKind` instead of sending again from a catch block. `send` to a named provider skips routing, retry and the idempotency chain.

BCC addresses never appear in visible headers; they are passed only as SMTP envelope recipients, so recipients cannot see the BCC list in the raw message.

### Batch and scheduled sending

To send the same content to many recipients, put them in `to`/`cc`/`bcc` and let the server fan out once.

The three recipient kinds differ: `to` and `cc` are visible to all recipients, while `bcc` **never appears in any visible header** and is delivered only as an SMTP envelope recipient. Verifying BCC requires two distinct addresses, one in `to` and one in `bcc`, then inspecting the headers received by the `to` mailbox.

Use `sendEach` when each recipient needs an independent delivery and its own result; one failure does not affect the others:

```java
BatchSendResult batch = sender.sendEach(message, null);
if (!batch.allSucceeded()) {
    batch.failures().forEach(item ->
            log.warn("recipient failed, recipient={}, phase={}",
                    item.recipient(), item.result().getFailureKind()));
}
```

Scheduled sending returns a scheduling acknowledgement rather than a delivery result; confirm actual delivery through business state:

```java
sender.sendAutoLater("order-notice:" + notificationId, message, Duration.ofHours(2));
sender.cancelScheduled("order-notice:" + notificationId);
```

The default scheduler is in-process and loses pending tasks on restart. Supply your own `MailScheduler` bean for multi-instance or restart-surviving schedules.

### Preflight check (fast-fail)

`EmailTransport.verify` connects and authenticates only, then closes immediately without sending anything, so configuration or network problems surface before delivery:

```java
TransportStatus status = sender.verifyDefault();
if (!status.available()) {
    log.warn("mail channel down, phase={}, detail={}",
            status.failureKind(), status.detail());
}
```

Suitable for startup self-checks, health checks or preflight before large batches. It opens a real connection, so do not call it per message.

`verifyAndSendAuto` chains the check with sending: a failed check returns a failure result without entering the retry or failover chain.

```java
SendResult result = sender.verifyAndSendAuto(message);
```

**A passed check is not a delivery guarantee**: failures can still occur between check and delivery, so trust the final `SendResult`.

A custom transport only needs `getName` and `send`; without overriding `verify` it reports available without probing, keeping the interface extension backward compatible. Override it when real probing is needed.

### Idempotency backend

### Idempotency backend

Idempotency is backed solely by the Redis implementation `RedisIdempotencyStore`, which claims keys atomically across instances via `SET NX`. The application must supply `peach-redis-tool-starter` and a usable `RedisDao`:

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redis-tool-starter</artifactId>
</dependency>
```

Without a `RedisDao`, auto-configuration falls back to `NoOpIdempotencyStore` and logs a warning. **That fallback provides no deduplication**, so concurrent sends with the same key may deliver duplicates; it is intended for local debugging only. Production must supply Redis or a custom `IdempotencyStore` bean.

Attachments need bytes or an authorized readable path. Inline content ids must match `cid:` references, and HTML templates escape variables. A missed `TemplateResolver` falls through; register an SPI when adding a resolver. Retry is consulted only after `RETRYABLE_BEFORE_SEND`, and the policy receives a synthetic exception. Authentication failures, bad addresses and `DELIVERY_UNKNOWN` are not retried automatically.

### Custom transports

Implement `EmailTransport` and register it as a Spring bean whose `getName()` matches an alias under `peach.email.providers`. Auto-configuration reuses that provider's connection context, so credentials stay in configuration. Non-SMTP channels such as cloud provider APIs plug in here without changing auto-configuration.

Runnable sample code is in `peach-email-quickstart`. Put real SMTP settings in `peach.email.providers` and recipients in the configuration center. Run one send scenario at a time.

## Boundaries

- SMTP passwords/tokens, full recipient lists, bodies and attachments must not enter logs.
- Automated sending requires a stable business idempotency key; idempotency depends on Redis, and without a `RedisDao` the module falls back to a no-op store that provides no deduplication.
- Retry only recoverable failures; do not blindly retry authentication, invalid addresses or invalid parameters.
- Provider failover must account for duplicate-send risk.
- The default scheduler for scheduled sending is in-process and loses pending tasks on restart; multi-instance deployments need a shared `MailScheduler`.
- Read receipts depend on the recipient client cooperating and can be declined, so they are not proof of delivery.
