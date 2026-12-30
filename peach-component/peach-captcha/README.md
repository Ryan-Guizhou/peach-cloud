# peach-captcha

[English](README.en-US.md) | 中文

`peach-captcha` 提供验证码生成、缓存、校验和频控扩展。业务侧只依赖 `peach-captcha-starter`。

## 结构

| 模块 | 职责 |
| --- | --- |
| `peach-captcha-autoconfigure` | `CaptchaService`、缓存实现、配置属性与自动装配 |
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

**依赖边界：** `peach-captcha-starter` 提供验证码默认实现所需的公共 API 和 Hutool；MEMORY 模式无需 Redis。`REDIS` 模式由业务显式引入 `peach-redis-tool-starter` 并配置可用 Redis。

公开入口是自动装配的 `CaptchaService`：

- `get(CaptchaVO)`：生成验证码挑战
- `check(CaptchaVO)`：前端一次校验，成功后下发一次性回执
- `verification(CaptchaVO)`：后端二次校验，回执一次性失效

默认 `peach.captcha.cache-type=MEMORY`、`peach.captcha.service-type=BLOCKPUZZLE`。集群共享缓存需改为 `REDIS`；此时若容器中没有 `RedisDao`，启动直接失败，不会静默退回单机内存。

## 配置

全部配置集中在 `peach.captcha` 下，由 `CaptchaProperties` 强类型承载。根下只有两项必须表态的选择，其余按用途分组：

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `enabled` | `true` | 是否装配验证码能力；关闭后所有请求返回验证码失效，登录链路仍可启动 |
| `cache-type` | `MEMORY` | 挑战与回执存储位置；多实例必须用 `REDIS` |
| `service-type` | `BLOCKPUZZLE` | 默认验证方式；仅在业务未显式指定类型时生效 |
| `challenge-ttl` | `3m` | 挑战与回执有效期 |
| `encrypt-coordinates` | `true` | 前端坐标/答案是否 AES-GCM 加密传输 |
| `image.jigsaw` | 空 | 滑块底图目录，需含 `original` 与 `slidingBlock` 子目录；留空用内置图 |
| `image.pic-click` | 空 | 文字点选底图目录 |
| `image.rotate` | 空 | 旋转底图目录 |
| `watermark.text` | `PEACHSOFT` | 水印文字 |
| `watermark.font` | `WenQuanZhengHei.ttf` | 字体名，或 `/fonts` 下的字体文件名 |
| `watermark.size` | `25` | 水印字号 |
| `click-word.font` / `size` / `style` | `WenQuanZhengHei.ttf` / `25` / `1` | 点选文字字体 |
| `click-word.count` | `4` | 需依次点击的汉字个数 |
| `block-puzzle.slip-offset` | `5` | 横坐标允许误差像素，纵坐标必须一致 |
| `block-puzzle.interference` | `0` | 干扰强度 0/1/2 |
| `rate-limit.enabled` | `true` | 是否启用频控 |
| `rate-limit.get-per-minute` | `100` | 获取接口每客户端每分钟上限 |
| `rate-limit.check-per-minute` | `100` | 校验接口每客户端每分钟上限 |
| `rate-limit.verify-per-minute` | `100` | 二次校验接口每客户端每分钟上限 |
| `rate-limit.failure-threshold` | `5` | 每分钟校验失败次数阈值 |
| `rate-limit.lock-duration` | `5m` | 触发阈值后的锁定时间 |
| `memory-cache.max-entries` | `1000` | 进程内缓存条目上限，仅 MEMORY 生效 |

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

登录场景下「是否启用验证码」与「使用哪种验证码」由数据库快码 `AUTH_LOGIN.CAPTCHA_ENABLED`、`AUTH_LOGIN.CAPTCHA_TYPE` 决定，平台设置页 `F0034` 是唯一修改入口。验证码组件本身不读取数据库，只负责按调用方传入的类型生成与校验。

两种开关的职责不同，不能互相替代：

| 开关 | 作用范围 | 关闭后果 |
| --- | --- | --- |
| `peach.captcha.enabled` | 组件级，部署时确定 | 所有验证码请求返回失效；登录链路仍可启动，但数据库若要求验证码则登录无法完成 |
| `AUTH_LOGIN.CAPTCHA_ENABLED` | 业务级，运行期可改 | 登录不再要求验证码；其他调用验证码的业务不受影响 |

认证模块通过 `LoginCaptchaService` 一次性装配全部已支持类型，登录策略在运行期切换类型无需重启。合法类型统一定义在 `peach-common` 的 `CaptchaTypeEnum`，认证与平台设置共用同一份取值，新增类型只需改这一处。关闭 `peach.captcha.enabled` 时 `LoginCaptchaService` 不装配，由自动配置的拒绝实现兜底，不会绕过开关继续签发挑战。

## 扩展

新增验证方式时，实现 `CaptchaService`（通常继承 `AbstractCacheService`），再新增一个声明类型编码与构造方式的 `CaptchaServiceProvider` 实现类，并把全类名写入 `META-INF/services/com.peach.captcha.provider.CaptchaServiceProvider`。缓存实现是封闭枚举，不提供 SPI 扩展点。

需要关闭整块能力时设置 `peach.captcha.enabled=false`；该开关默认开启。
