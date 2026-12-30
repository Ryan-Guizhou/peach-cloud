# Peach Email 接入与排障

## 业务接入

1. 在实际发送的业务模块核对 `peach-email-starter`。从现有部署配置和 `EmailProperties` 找到 `peach.email` 下的 provider 配置，凭证由部署环境提供。
2. 构造器注入 `MailClient`，用 `EmailMessage.builder()` 组装发件人、收件人、主题和正文。HTML 正文使用已确认可用的渲染结果；模板解析流程见 [模板场景](patterns.md#html-与模板解析)。按模板上下文处理不可信变量。
3. 已指定 provider 时调用 `send(providerName, message)`。需要自动路由和发送治理时调用 `sendAuto(message)`，用稳定业务事件标识设置 `idempotencyKey`。同一业务发送的重试应保留原键。
4. 按 `SendResult.isSuccess()` 和 `getFailureKind()` 接入业务结果。遇到 `DELIVERY_UNKNOWN` 保留待确认状态，由既有流程核对发送结果，避免换键重发或直接切换 provider。

消息构造、附件和结果处理集中见 [使用样例](patterns.md)，本页只维护接入与排障导航。


从现有示例定位完整调用。配置、幂等或投递结果有疑问时，只读下方对应条目。

## 实现与排障

下表路径相对 `peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/`。

| 当前目标 | 源码符号 | 核对内容 |
| --- | --- | --- |
| 指定/自动发送 | `service/MailClient.java` | send 与 sendAuto 的治理差异、失败分类、并发认领及结果未知时的处理 |
| provider 排序/发现 | `router/ProviderRouter.java`、`autoconfigure/EmailProviderRegistrar.java`、`enums/MailProviderEnum.java` | 实际候选、凭据与优先级，不从 default-provider 名称推断路由结果 |
| 配置/Bean 覆盖 | `autoconfigure/EmailProperties.java` 与当前自动配置 | 绑定、默认值、必需运行依赖和用户覆盖 |
| 幂等 | `IdempotencyStore` 与当前实现 | 本地保护和跨节点原子认领区别、结果存储与外部 SMTP 副作用先后 |
| 模板 | `template/TemplateManager.java`、resolver/renderer | 模板来源、解析与渲染；不要假定发送方法自动完成模板渲染 |
| 附件/内嵌资源 | `core/EmailMessage.java` 与 MIME 构建路径 | 数据来源、大小/读取权限、流所有权和失败行为 |
| 重试/资源关闭 | RetryPolicy、MailFailureKind、`smtp/SmtpTransport.java` | 可重试/永久失败/结果未知的区别，中断、连接独占与关闭 |

## 用法示例

接入样例位于 `peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/`。指定 provider 查 `WelcomeEmailExample.java`，自动发送与幂等查 `IdempotentSendExample.java`，附件查 `AttachmentEmailExample.java`。模板与内嵌资源查 TemplateEmailExample.java，扩展装配查 config/EmailExtensionConfiguration.java。运行入口使用真实 SMTP，MockEmailTransportConfiguration 只位于 src/test。只有实际 SMTP 结果才能证明真实投递。

新 transport/resolver 仅同步当前 SPI/Bean 注册和直接调用契约；不重复创建邮件框架。默认端口、SSL、重试参数以实际 Properties、router 与 transport 为准，已修复问题不作为永久限制传播。
