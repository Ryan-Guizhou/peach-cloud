# peach-rocket

English | [中文](README.md)

A RocketMQ integration starter providing unified publishing, annotation routing, dynamic consumers, consumer idempotency, transaction messages, authenticated encrypted envelopes, and Outbox. Production acceptance has not passed. Control flow is in the [guide](../../docs/rocket-guide.md) (Chinese).

## Integration

| Module | Responsibility |
| --- | --- |
| peach-rocket-autoconfigure | Public APIs, defaults, auto-configuration, SPI |
| peach-rocket-starter | Business entry point, aggregating RocketMQ Spring and Admin runtime dependencies |
| peach-rocket-jdbc | Explicitly optional durable idempotency/Outbox, requiring a DataSource and DDL |
| peach-rocket-quickstart | Real-Broker and in-process samples/tests |

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-rocket-starter</artifactId>
</dependency>
```

Minimal development configuration (without production durability/security):

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer
peach:
  rocket:
    namespace: dev
    app-name: order-service
    topic:
      auto-create: false
```

Pre-create `dev-biz-order` for the current naming settings. Publish through `MqPublisher.publish(event)`; an event can declare `@MqEvent(topic="order", tag="created", key="#orderId")`. Consumers implement `MqMessageHandler<OrderCreatedEvent>` and declare `@MqConsumer(topic="order", tag="created", consumerGroup="order-created-consumer")`. Annotation keys only allow read-only property paths; runtime `MqSendOptions.key` is literal text.

## Production boundaries

- Default in-memory stores are development-only. Explicitly enable `production=true`, durable/fenced/renewable stores, ACL/TLS, and AES_GCM_AAD encryption of all payloads without legacy downgrade. The platform pre-creates Topics.
- Deduplication defaults to stable envelope `messageId` as the event ID; business query keys and Broker message IDs cannot replace it. Business side effects still require unique constraints, state machines, or downstream idempotency.
- Outbox is disabled by default. Ordinary production publish requires a business transaction on the same DataSource; `publishStandalone` explicitly publishes independently. Sends and database ACKs are not atomic: delivery remains at-least-once, timeouts may follow delivery, and one-way sends have no Broker ACK.
- Ordinary orderly sends require a stable shardingKey. Production rejects orderly Outbox and broadcasting. Strict global ordering across instances is Unsupported.
- Bounded encoding, envelope/Header/JSON sizes, publishing/consumption admission, and Consumer drain still require capacity and shutdown drills across all publishing paths. SKIP requires successful durable recording. Replay is a programmatic SPI, without an HTTP management endpoint.
- Consumer Group prefixing defaults on to isolate environments. Decide Group names and initial offsets before the first deployment. Strict mode provides fail-closed checks; external acceptance remains necessary.

## Calls

Propagate failures that should be retried. A timed-out or cancelled `publishAsync` does not prove the broker missed the message; check the stable event identity before sending again. An orderly send orders one shardingKey only. Delay seconds must fall on a level the adapter and the broker both support.

Transaction messages hand the local action to the `MqTransactionHandler` for that payload. Return `UNKNOWN` when there is no commit evidence. Do not treat an in-thread flag as `ROLLBACK`. Do not run Outbox and a transaction message for the same business action. Publish, claim, Outbox, and transaction-check flow are in the [guide](../../docs/rocket-guide.md) (Chinese).

Runnable sample code is in `peach-rocket-quickstart`. NameServer, producer group and `peach.rocket.*` come from Nacos, and topics are pre-created. Enabling JDBC requires `MQ_OUTBOX_EVENT` and `MQ_CONSUME_RECORD`. Run one scenario per start.

## Further reading

Publish, consume, idempotency, Outbox and transaction-message flow are in the [guide](../../docs/rocket-guide.md) (Chinese). Versions come from the module POM and the current BOM. Scan the final artifact to assess security.
