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
    Auto --> Registrar[EmailProviderRegistrar]
    Registrar --> Enum[MailProviderEnum]
    Auto --> Send[MailClient]
    Send --> Router[ProviderRouter]
    Router --> Transport[SmtpTransport]
```

## 接入

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-email-starter</artifactId>
</dependency>
```

**Starter 运行依赖：** `peach-email-starter` 显式提供 Jakarta Mail、FreeMarker 和 Commons Lang。AutoConfigure 内的 `optional` 仅表示编译期条件适配，不由业务服务补齐默认 SMTP 与模板引擎所需的类。

Provider 凭据从环境变量、配置中心或密钥服务提供。

### 配置

未配置 `peach.email.default-provider` 时默认使用 QQ 邮箱。主机、端口和加密方式在未显式配置时由内置元数据补齐，账号与授权码必须由部署环境提供。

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

`providers` 的 key 是自定义别名，`provider` 绑定内置元数据：`qq`、`ali`、`163`、`126`、`gmail`、`custom`。未配置 `provider` 时按别名同名匹配，仍未匹配则要求显式提供 `host`。

只有同时提供 `username` 与 `password` 的条目才会注册为发送候选。缺少凭据的条目记录告警后跳过，不会参与故障转移；全部条目都不可用时应用仍可启动，发送返回 `PERMANENT_BEFORE_SEND`。

QQ、163、126、Gmail 均要求使用独立授权码，不是登录密码。

### 调用

构造器注入 `MailClient` 和 `TemplateManager`。模板渲染和发送是两个步骤，模板 ID 由受控映射得到。

```java
String html = templates.renderById("order-notice", Map.of("name", displayName));
EmailMessage message = EmailMessage.builder()
        .from(configuredSender)
        .to(List.of(primaryRecipient))
        .cc(List.of("audit@example.com", "manager@example.com"))
        .bcc(List.of("archive@example.com"))
        .subject("Order notice")
        .text("Your order status changed.")
        .html(html)
        .priority(MailPriority.HIGH)
        .requestReadReceipt(true)
        .idempotencyKey("order-notice:" + notificationId)
        .build();
SendResult result = sender.sendAuto(message);
if (!result.isSuccess()) {
    throw new IllegalStateException("Email failed: " + result.getFailureKind());
}
```

`notificationId` 要能跨重试复用。失败由业务决定返回、登记还是人工核查，不要在 catch 里无条件再发一次。指定 Provider 的 `send` 不走自动路由、重试和幂等链。

密送地址不会出现在任何可见头部，只作为 SMTP 信封收件人投递，因此收件人无法从原始邮件中看到密送名单。

### 批量与定时

同一份内容发给多个收件人时，直接填 `to`/`cc`/`bcc`，由服务端一次分发，成本最低。

三种收件人语义不同：`to` 主送、`cc` 抄送均可见；`bcc` 密送**不出现在任何可见头部**，只作为 SMTP 信封收件人投递，收件人无法从原始邮件中看到密送名单。验证密送是否生效需要用两个不同地址，分别放 `to` 与 `bcc`，然后检查 `to` 邮箱收到的头部。

需要逐收件人独立送达或需要各自结果时用 `sendEach`，单个失败不影响其余收件人：

```java
BatchSendResult batch = sender.sendEach(message, null);
if (!batch.allSucceeded()) {
    batch.failures().forEach(item ->
            log.warn("recipient failed, recipient={}, phase={}",
                    item.recipient(), item.result().getFailureKind()));
}
```

定时发送返回调度回执而非投递结果，真正的投递结果由业务状态核对：

```java
sender.sendAutoLater("order-notice:" + notificationId, message, Duration.ofHours(2));
sender.cancelScheduled("order-notice:" + notificationId);
```

默认调度器是进程内实现，应用重启后未执行的任务丢失。多实例或需要跨重启存活时，提供自己的 `MailScheduler` Bean 覆盖默认实现。

### 提前校验（fast-fail）

`EmailTransport.verify` 只建立连接并认证后立即关闭，不发送任何邮件，用于把配置或网络问题挡在投递之前：

```java
TransportStatus status = sender.verifyDefault();
if (!status.available()) {
    log.warn("mail channel down, phase={}, detail={}",
            status.failureKind(), status.detail());
}
```

适合启动自检、健康检查或大批量发送前的预检。校验会真实建连，有网络开销，不要每封邮件都调用。

`verifyAndSendAuto` 把校验与发送串起来：校验失败直接返回失败结果，不进入重试与故障转移链。

```java
SendResult result = sender.verifyAndSendAuto(message);
```

**校验通过不等于投递成功**：校验与投递之间仍可能发生故障，最终结果以 `SendResult` 为准。

自定义传输只需实现 `getName` 与 `send`；未覆盖 `verify` 时默认返回可用但不做探测，保证接口扩展不破坏既有实现。需要真实探测时覆盖它。

### 幂等实现选择

### 幂等实现

幂等存储统一使用 Redis 实现 `RedisIdempotencyStore`，通过 `SET NX` 实现跨实例原子认领。应用需提供 `peach-redis-tool-starter` 与可用 `RedisDao`：

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-redis-tool-starter</artifactId>
</dependency>
```

未提供 `RedisDao` 时，自动配置退回 `NoOpIdempotencyStore` 并记录告警。**该兜底不具备去重能力**，同一幂等键并发调用仍可能重复外发，仅适合本地调试。生产环境必须提供 Redis 或自定义 `IdempotencyStore` Bean。

附件需要字节内容或已授权的可读路径。内嵌资源的 contentId 必须与 HTML 里的 `cid:` 一致。HTML 模板对变量做转义。`TemplateResolver` 未命中时继续后续解析器，全部未命中则失败；新增 resolver 同时提供 SPI 注册。

重试只在 `RETRYABLE_BEFORE_SEND` 之后询问 `RetryPolicy`。策略拿到的是合成异常，不能按原始 `ConnectException` 类型选择。认证失败、地址错误和 `DELIVERY_UNKNOWN` 不自动重试；未知结果保留占用，等待核查。

### 扩展自定义传输

实现 `EmailTransport` 并注册为 Spring Bean，Bean 的 `getName()` 需与 `peach.email.providers` 中的别名一致。自动配置会复用同名提供商的连接上下文，因此凭据仍集中在配置中。云厂商 API 直发等非 SMTP 通道按此接入，无需改动自动配置。

可运行示例在 `peach-email-quickstart`。`peach.email.providers` 提供真实 SMTP，示例收件人放在配置中心。一次只跑一种发送。

## 边界

- SMTP 密码、授权码、完整收件人列表、正文和附件内容不得进入日志。
- 自动发送需要稳定业务幂等键；幂等存储依赖 Redis，缺少 `RedisDao` 时退回无操作实现，不提供去重保证。
- 重试仅覆盖可恢复故障；认证失败、地址无效和参数错误不盲目重试。
- Provider 故障转移必须评估重复发送风险。
- 定时发送的默认调度器是进程内实现，重启后未执行任务丢失；多实例需提供共享 `MailScheduler`。
- 已读回执依赖收件人客户端配合，对方可拒绝发送，不能作为送达证明。
