# peach-captcha

[English](README.en-US.md) | 中文

`peach-captcha` 提供验证码生成、缓存、校验和频控扩展。业务侧只依赖 `peach-captcha-starter`。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-captcha-autoconfigure` | `CaptchaService`、缓存/Provider、配置和自动装配 |
| `peach-captcha-starter` | 业务接入依赖入口 |
| `peach-captcha-quickstart` | 最小可运行接入验证 |

```mermaid
flowchart LR
    App[业务服务] --> Starter[peach-captcha-starter]
    Starter --> Auto[peach-captcha-autoconfigure]
    Quick[peach-captcha-quickstart] --> Starter
    Auto --> Service[CaptchaService]
    Service --> Cache[CaptchaCacheService]
```

## 接入

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-captcha-starter</artifactId>
</dependency>
```

**依赖边界：** `peach-captcha-starter` 提供验证码默认实现所需的公共 API 和 Hutool；MEMORY 模式无需 Redis。`REDIS` 模式由业务显式引入 `peach-redis-tool-starter` 并配置可用 Redis，缺少 Redis Bean 时不能把集群缓存当作已启用。

公开入口是自动装配的 `CaptchaService`：

- `get(CaptchaVO)`：生成验证码
- `check(CaptchaVO)`：前端一次校验
- `verification(CaptchaVO)`：后端二次校验，令牌一次性失效

默认 `peach.captcha.cache-type=MEMORY`、`peach.captcha.service-type=BLOCKPUZZLE`。集群共享缓存需改为 `REDIS`，并自行接入 Redis。

## 调用

受保护动作前固定两次校验：`get` 拿到挑战和 token，用户作答后 `check`，再从成功结果取出 `captchaVerification`，在登录或提交前调用 `verification`。任一步失败就停止，不继续业务动作。已经消耗的验证码不能拿去判断另一条分支。

`TEXT` 加 `MEMORY` 只适合单实例理解调用链。多实例要用能够共享挑战状态的缓存，节点 A 生成、节点 B 校验需要实际验证。验证码不替代用户认证、权限和接口限流。

可运行示例在 `peach-captcha-quickstart`，覆盖通过、错误答案、过期 token 和缺少 token。示例里构造正确答案的辅助方法不提供给生产前端。

## 边界

- 验证码不替代登录风控、账号锁定和设备识别。
- 集群场景的缓存必须具备跨实例共享语义，不能把单机内存缓存描述为生产级共享能力。
- 不记录验证码明文、缓存凭据或用户敏感信息。
- 验证码成功后删除、失败次数和频控策略以当前实现与业务配置为准，不从历史 README 推断。

## 登录验证码

认证模块按登录策略选择 `BLOCKPUZZLE` 或 `CLICKWORD`。需要在同一应用装配多个类型时，可通过 `CaptchaServiceAutoconfigure.createService` 传入属性、当前应用的缓存服务和已注册类型。默认 Starter 仍按配置装配单个服务。两类挑战和回执分别存储，验证回执仅可消费一次。
