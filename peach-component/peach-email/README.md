# peach-email

[English](README.en-US.md) | 中文

`peach-email` 统一封装邮件模型、SMTP 传输、Provider 路由、模板、重试和幂等扩展。业务模块通过 `peach-email-starter` 接入。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-email-autoconfigure` | 公共 API、SMTP/模板/重试/幂等实现与自动装配 |
| `peach-email-starter` | 业务接入依赖入口 |
| `peach-email-quickstart` | 最小启动与 Provider 配置验证 |

```mermaid
flowchart LR
    App[业务服务] --> Starter[peach-email-starter]
    Starter --> Auto[peach-email-autoconfigure]
    Quick[peach-email-quickstart] --> Starter
    Auto --> Send[EmailSendService]
    Send --> Provider[EmailTransport]
```

## 接入

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-email-starter</artifactId>
</dependency>
```

**Starter 运行依赖：** `peach-email-starter` 显式提供 Jakarta Mail、FreeMarker 和 Commons Lang。AutoConfigure 内的 `optional` 仅表示可编译的条件适配，不应由业务服务额外补齐默认 SMTP 和模板引擎所需的类；Quickstart 直接依赖 Starter 验证其运行契约。

Provider 凭据从环境变量、配置中心或密钥服务提供。

### 调用

构造器注入 `EmailSendService` 和 `TemplateManager`。模板渲染和发送是两个动作，模板 ID 由受控映射得到。

```java
String html = templates.renderById("order-notice", Map.of("name", displayName));
EmailMessage message = EmailMessage.builder()
        .from(configuredSender)
        .to(List.of(authorizedRecipient))
        .subject("Order notice")
        .text("Your order status changed.")
        .html(html)
        .idempotencyKey("order-notice:" + notificationId)
        .build();
SendResult result = sender.sendAuto(message);
if (!result.isSuccess()) {
    throw new IllegalStateException("Email failed: " + result.getFailureKind());
}
```

`notificationId` 要能跨重试复用。失败由业务决定返回、登记还是人工核查，不要在 catch 里无条件再发一次。指定 Provider 的 `send` 不走自动路由、重试和幂等链。

附件需要字节内容或已授权的可读路径。内嵌资源的 contentId 必须与 HTML 里的 `cid:` 一致。HTML 模板对变量做转义。`TemplateResolver` 未命中时继续后续解析器，全部未命中则失败；新增 resolver 同时提供 SPI 注册。

重试只在 `RETRYABLE_BEFORE_SEND` 之后询问 `RetryPolicy`。策略拿到的是合成异常，不能按原始 `ConnectException` 类型选择。认证失败、地址错误和 `DELIVERY_UNKNOWN` 不自动重试；未知结果保留占用，等待核查。

可运行示例在 `peach-email-quickstart`。`peach.email.providers` 提供真实 SMTP，示例收件人放在配置中心。一次只跑一种发送。

## 边界

- SMTP 密码、授权码、完整收件人列表、正文和附件内容不得进入日志。
- 自动发送需要稳定业务幂等键；生产多实例不能把内存 `IdempotencyStore` 当作持久化保证。
- 重试仅覆盖可恢复故障；认证失败、地址无效和参数错误不盲目重试。
- Provider 故障转移必须评估重复发送风险。
