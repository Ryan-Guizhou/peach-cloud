---
name: using-peach-email
description: 接入邮件通知、模板邮件、附件、自动重试或指定 SMTP provider 时使用，也用于修改邮件传输与幂等契约。
---

# Peach 邮件

## 接入起点

先选择指定发送或自动治理。自动发送应把成功、可重试、永久失败和待确认分别写回业务状态。见[通知发送与结果处理](references/patterns.md#把发送结果写回通知状态)。

在发送方模块核对 `peach-email-starter`，构造器注入 `MailClient`。先选指定发送或自动发送，再按 [接入步骤](references/usage.md#业务接入) 构造消息和处理结果。

## 按场景选择入口

| 当前目标 | 入口与容易忽略的边界 |
| --- | --- |
| 指定 provider 直接发送 | `MailClient.send(providerName, message)`；不等价于 sendAuto 的治理链 |
| 自动选择、重试、故障转移 | `sendAuto(message)`；稳定业务幂等键和失败分类决定后续动作 |
| 逐收件人独立送达 | `sendEach(message, provider)`；单个失败不影响其余，返回逐人结果 |
| 定时发送 | `sendAutoLater(taskId, message, delay)` / `cancelScheduled`；默认调度器重启丢任务 |
| 发送前预检 | `verify` / `verifyDefault` / `verifyAll`；真实建连但不发信，校验通过不等于投递成功 |
| 模板或附件 | 先查 `EmailMessage`、`TemplateManager` 和当前 resolver，明确资源来源/读取权限；模板解析流程见 [样例说明](references/patterns.md#html-与模板解析) |
| 新 SMTP provider | `MailProviderEnum` 增加内置元数据；非 SMTP 通道实现 `EmailTransport` 并注册为同名 Spring Bean |

## 核心不变量

- 业务通过 `MailClient` 和现有契约发送，不在业务模块自行创建 JavaMail Session 或复制 SMTP 发送逻辑。
- SMTP 密码/授权码、收件人列表、完整正文和附件内容不进入日志、异常、测试快照或文档。
- 自动发送使用稳定业务幂等键；生产多实例不能把默认内存 `IdempotencyStore` 当成持久化保证。
- 重试只覆盖可恢复故障；认证失败、地址无效、参数错误不盲目重试。
- provider 故障转移和重试必须评估重复发送风险。
- 附件/内嵌资源校验文件名、大小、类型、来源、路径和读取权限，避免路径越界和不可信内容。
- 新增内置服务商改 `MailProviderEnum`；新增非 SMTP 通道实现 `EmailTransport` 并注册同名 Spring Bean，不再新增 SPI 文件。
- 新 `EmailTransport` / `TemplateResolver` 同步考虑 SPI/自动配置、优先级、资源关闭及受影响的现有测试契约。
- 模板变量使用受控输入；不可信 HTML 按来源执行转义或净化。

具体配置和当前默认实现按需读取现有 `references/usage.md`。

## 按需资料

[家族 README](../../../peach-component/peach-email/README.md) 写依赖、调用和失败语义，可运行示例在 `peach-email-quickstart`。

## 使用后增量自查

- [ ] 核对本次 send / sendAuto 选择、Provider 名称、真实账号来源、注册和优先级；未把直接发送当作自动治理链。
- [ ] 核对通知幂等键跨重试稳定；共享 Store 保留原子认领/所有权/UNKNOWN 语义，单 JVM TTL 不被写成多实例保证。
- [ ] 检查 RETRYABLE_BEFORE_SEND、永久失败和 DELIVERY_UNKNOWN 的不同后续动作；策略接收合成 MessagingException，不按拿不到的原始异常判断。
- [ ] 模板先解析渲染、再设置正文，变量按上下文转义；附件/CID 有真实内容、大小/来源边界和清晰资源关闭责任。
- [ ] 复核新增日志、异常与测试快照不包含凭据、收件人、完整正文和附件；Mock 仅在测试夹具，运行场景可实际选择。
- [ ] 新增内置服务商只改 `MailProviderEnum`；自定义传输以同名 Spring Bean 注册且复用配置凭据，未再引入 SPI 文件或空壳 Transport。
- [ ] 密送只在 `bcc` 中声明，未写入可见头部；批量抄送用 `cc` 而非重复 `to`。
- [ ] 定时发送核对调度器实现：默认进程内调度重启丢任务，多实例需共享 `MailScheduler`；未把调度回执当作投递成功。
- [ ] 核对应用已引入 `peach-redis-tool-starter` 并提供 `RedisDao`；缺少时退化为 `NoOpIdempotencyStore`，此时无去重能力，未把该兜底当作生产方案。
- [ ] 预检调用位置合理（启动自检或批量前），未在每封邮件前调用；未把 `verify` 通过当作投递成功。
- [ ] 自定义传输未覆盖 `verify` 时按"未探测"处理，未据此宣称通道健康。
