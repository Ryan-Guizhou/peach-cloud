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
    Auto --> Send[EmailSendService]
    Send --> Provider[EmailTransport]
```

## Integration

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-email-starter</artifactId>
</dependency>
```

**Starter runtime dependencies:** `peach-email-starter` explicitly provides Jakarta Mail, FreeMarker and Commons Lang. Optional entries in AutoConfigure describe compile-time adapters rather than permission for the Starter to omit classes required by default SMTP and template behavior. The Quickstart now validates the Starter without adding those dependencies directly.

Supply provider credentials through environment variables, configuration services or secret management.

### Calls

Inject `EmailSendService` and `TemplateManager`. Rendering and sending are separate steps, and the template id comes from a controlled mapping. Build an `EmailMessage` with a stable `idempotencyKey`, then call `sendAuto`. If `SendResult` is not successful, propagate `failureKind` instead of sending again from a catch block. `send` to a named provider skips routing, retry and the idempotency chain.

Attachments need bytes or an authorized readable path. Inline content ids must match `cid:` references, and HTML templates escape variables. A missed `TemplateResolver` falls through; register an SPI when adding a resolver. Retry is consulted only after `RETRYABLE_BEFORE_SEND`, and the policy receives a synthetic exception. Authentication failures, bad addresses and `DELIVERY_UNKNOWN` are not retried automatically.

Runnable sample code is in `peach-email-quickstart`. Put real SMTP settings in `peach.email.providers` and recipients in the configuration center. Run one send scenario at a time.

## Boundaries

- SMTP passwords/tokens, full recipient lists, bodies and attachments must not enter logs.
- Automated sending requires a stable business idempotency key; an in-memory `IdempotencyStore` is not a production multi-instance persistence guarantee.
- Retry only recoverable failures; do not blindly retry authentication, invalid addresses or invalid parameters.
- Provider failover must account for duplicate-send risk.
