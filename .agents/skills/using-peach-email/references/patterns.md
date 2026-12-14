# 邮件接入样例

## 自动发送通知

业务模块依赖 peach-email-starter，构造器注入 com.peach.email.service.EmailSendService。使用 com.peach.email.core.EmailMessage、SendResult 和 java.util.List。以下片段位于返回 SendResult 的业务方法中，地址、主题和正文为已校验输入，notificationId 为稳定通知标识。

```java
EmailMessage message = EmailMessage.builder()
        .from(sender)
        .to(List.of(recipient))
        .subject(subject)
        .text(body)
        .idempotencyKey(notificationId)
        .build();
SendResult result = emailSendService.sendAuto(message);
return result;
```

## 指定发送与失败处理

明确指定 provider 时使用 send(providerName, message)。自动路由使用 sendAuto，同一通知重试保留原业务键。调用方根据 isSuccess() 和 getFailureKind() 更新已有通知流程。

| 结果 | 业务处理 |
| --- | --- |
| 成功 | 按业务契约保存发送结果 |
| RETRYABLE_BEFORE_SEND | 按已有重试预算处理，并核对框架内已经执行的尝试 |
| PERMANENT_BEFORE_SEND | 修正参数或认证配置，进入既有失败流程 |
| DELIVERY_UNKNOWN | 保留待确认状态并核对投递结果，防止重复通知 |

跨实例幂等需要核对生产 Store 的持久化与原子认领。指定 send 不经过 sendAuto 的治理链，不能因消息填写了 idempotencyKey 就假设具备相同的重试、故障转移或幂等保证。

### 把发送结果写回通知状态

以下接在自动发送方法的 `sendAuto(message)` 之后。假设业务已有通知记录，`notificationId` 是该记录的稳定业务标识，也是构造消息时的幂等键。`notifications` 是业务自行实现的状态服务，示例方法名表示状态转换，Peach 邮件模块提供的是 `SendResult`。

```java
if (result.isSuccess()) {
    notifications.markSent(notificationId);
} else {
    switch (result.getFailureKind()) {
        case DELIVERY_UNKNOWN -> notifications.markPendingConfirmation(notificationId);
        case RETRYABLE_BEFORE_SEND -> notifications.recordRetryableFailure(notificationId);
        case PERMANENT_BEFORE_SEND -> notifications.recordPermanentFailure(notificationId);
    }
}
```

通知状态写入使用当前业务的并发保护。可重试状态由既有调度按剩余预算决定下一次尝试，重建消息时沿用 `notificationId`。待确认状态先核实投递情况，避免自动换键、切换 provider 或直接重发。SMTP 返回成功后若状态写入失败，也按结果不确定处理，保留同一标识供核对。状态服务只记录必要标识和失败分类。

## 文本附件与内嵌资源

以下片段依据 AttachmentEmailExample，额外使用 com.peach.email.core.Attachment 和 java.nio.charset.StandardCharsets；guideText 为已校验大小的文本，其他输入与上方一致，所在方法返回 SendResult。

```java
Attachment attachment = new Attachment(
        "guide.txt", "text/plain", guideText.getBytes(StandardCharsets.UTF_8),
        null, Attachment.AttachmentType.ATTACHMENT.getType());
EmailMessage message = EmailMessage.builder()
        .from(sender)
        .to(List.of(recipient))
        .subject(subject)
        .text(body)
        .addAttachment(attachment)
        .idempotencyKey(notificationId)
        .build();
return emailSendService.sendAuto(message);
```

三参数 Attachment 的 content/path 均为空；当前 MimeMessageBuilder 会在缺少字节内容时校验本地文件路径，空路径会抛 MessagingException，并非静默跳过。应像上方一样提供实际字节或经过授权的可读文件路径。大附件、外部资源和内嵌资源按 MIME 实现核对读取权限、大小、数据源关闭与 CID 引用；不能照搬上方小文本整体读入内存。生产通知使用稳定 notificationId，不复制 quickstart 为每次演示生成随机键的做法。

## HTML 与模板解析

EmailMessage.builder().html(renderedHtml) 是现有 HTML 正文入口，renderedHtml 必须来自已确认可用的渲染链，按变量所在上下文转义或净化，发送方法不会自动渲染模板。

TemplateManager 按 resolver 顺序选择第一个非空白路径；未命中继续尝试 SPI 与内置解析器，全部未命中明确失败。先 renderById 再设置 EmailMessage.html，模板变量按 HTML 上下文转义。完整流程见 TemplateEmailExample；QuickstartTemplateResolver 与 META-INF/services 展示注册。

## 重试、幂等和 SMTP 扩展

业务覆盖 RetryPolicy 时参考 FixedDelayRetryPolicy：显式配置尝试次数与固定延迟，EmailSendService 只在 RETRYABLE_BEFORE_SEND 后调用策略，并传入合成 MessagingException；策略无法取得原始连接异常，不能按 ConnectException 等根因类型判断。认证、地址失败不重试，仍须服从发送服务的失败分类，DELIVERY_UNKNOWN 不自动重发。

EmailExtensionConfiguration 展示构造器参数、条件装配及 TTL / 容量配置，复用支持原子认领的 SimpleIdempotencyStore。旧 sample 的 exists 后 store 非原子 TTL 实现不再复制；生产多实例提供共享 ClaimingIdempotencyStore，并保留未知结果占用与所有权语义。

QuickstartSmtpTransport 使用 quickstart-smtp 名称，SPI 只注册 Transport；还须配置同名 peach.email.providers.quickstart-smtp 的 host、port、ssl、username、password 和 priority。凭据来源为 Nacos，关闭和发送失败处理仍归现有 SMTP 封装。
