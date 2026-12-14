---
name: using-peach-storage
description: 为业务接入上传、下载、对象键、签名地址、浏览器直传或分片时使用，也用于修改存储路由与 Provider。
---

# Peach 存储

## 接入起点

上传时保存后续定位所需的字段，下载先按业务归属授权。[档案下载](references/patterns.md#下载与资源关闭)演示如何复用对象定位并关闭输入流。

在业务模块核对 `peach-store-starter`，注入 `StorageTemplate`。从对象所属业务确定 provider 与 objectKey，按目标操作核对 capability 和流关闭责任。

## 按场景选择入口

| 当前目标 | 入口与容易忽略的边界 |
| --- | --- |
| 普通上传/下载 | `StorageTemplate`；objectKey 不是本机路径或完整 URL |
| 显式 provider 路由 | `StorageTemplate.provider(name)` 或命名参数重载；不依赖猜测默认 provider |
| 直传/分片等特殊能力 | 先核对 `StorageCapability` 和目标 provider 支持范围 |
| 新增 provider / 资源关闭 | 区分 `StorageProviderFactory`、`StorageProvider` 与 registry 的职责 |
| 对象操作加数据库写入 | 单独设计部分失败/补偿，不以 @Transactional 宣称跨存储原子性 |

## 核心不变量

- 业务优先通过 `StorageTemplate` 和现有统一契约访问存储，不在业务层散落厂商 SDK。
- `objectKey` 表示业务对象 key，统一 `/` 语义；拒绝本地绝对路径、URL、`..` 越界和不可信路径逃逸。
- `StorageProviderFactory` 负责类型匹配、启动期校验与 Provider 创建；`StorageProvider` 负责运行期能力和资源生命周期。
- Provider 能力通过 `StorageCapability`/`capabilities()` 明示；业务在直传、分片、大文件等场景先检查能力，不依靠异常猜测。
- SDK client、连接池、线程等资源必须有明确关闭路径。
- `copy`、`move`、批量删除、对象存储 + DB 组合操作不宣称分布式事务；必须设计部分成功、重试、幂等或补偿边界。
- 大对象优先流式/分片/直传，不对无上限输入整体读入内存。
- secret、签名 URL、上传 token 不进入日志和正式文档。

新增 Provider 同时检查 `StorageType`、Provider、Factory、SPI/自动配置、配置校验及受影响的现有测试契约。涉及当前模块的具体配置或 capability 时按需读取现有 `references/usage.md`。

## 按需资料

[家族 README](../../../peach-component/peach-storage/README.md) 写依赖、调用和失败语义，可运行示例在 `peach-store-quickstart`。

## 使用后增量自查

- [ ] 逐个入口检查 provider、bucket、objectKey 与用户/业务归属；没有将 URL、本机路径或越界输入当对象 key。
- [ ] 可选操作先核对 capability；上传/下载流、SDK 和共享 Client 的生命周期由明确拥有者管理。
- [ ] 复制、移动、批量删除和数据库写入检查部分成功、补偿及精确清理；失败数量不足时不更新全部业务记录。
- [ ] 直传/分片检查授权范围、TTL、大小、服务端会话归属、真实 ETag、完成后的核对与取消/到期清理；prepare 不被当作已上传。
- [ ] 失败清理不覆盖主异常，签名 URL/token/凭据不进入日志；实际 Provider 支持范围和本次场景输入已写清。
