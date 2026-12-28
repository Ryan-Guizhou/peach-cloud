# peach-storage

[English](README.en-US.md) | 中文

最后更新时间：2026-09-11
artifactId：`peach-storage`
类型：统一存储组件聚合模块

## 模块定位

`peach-storage` 提供统一存储入口，通过 `StorageTemplate` 屏蔽 LOCAL、OSS、OBS、S3、MinIO、COS、BOS、Ceph 等 provider 差异。业务模块通过 `peach-store-starter` 接入，不直接调用厂商 SDK。

## 子模块

| 子模块 | 职责 |
| --- | --- |
| `peach-store-autoconfigure` | 核心 API、请求响应模型、provider SPI、自动配置和默认实现 |
| `peach-store-starter` | 对业务模块暴露的 starter |
| `peach-store-quickstart` | LOCAL provider 最小闭环示例，生产模块不得反向依赖 |

## 核心对象

| 对象 | 说明 |
| --- | --- |
| `StorageTemplate` | 业务统一入口，支持默认 provider 和命名 provider |
| `StorageProvider` | 运行期存储 SPI |
| `StorageProviderFactory` | 启动期 provider 创建和校验 SPI |
| `StorageProviderRegistry` | provider 注册、查找和关闭 |
| `StorageProperties` | 绑定 `peach.storage` 配置 |
| `StoragePathUtil` | 对象 key 规范化和越界保护 |
| `StorageLogSanitizer` | 敏感日志脱敏 |

## 接入方式

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-store-starter</artifactId>
</dependency>
```

最小配置：

```yaml
peach:
  storage:
    enabled: true
    primary: local
    providers:
      local:
        type: LOCAL
        bucket-name: app-local
        root-path: D:/data/peach-storage
        prefix: dev/app
        domain: http://localhost/files
```

## 使用示例

```java
@Resource
private StorageTemplate storageTemplate;

public UploadResult upload(UploadContent content) {
    return storageTemplate.upload(UploadObjectRequest.builder()
            .objectKey("docs/readme.txt")
            .content(content)
            .contentType(StorageContentType.TEXT_PLAIN_UTF8)
            .build());
}
```

指定 provider：

```java
storageTemplate.upload("archive", request);
storageTemplate.download("archive", downloadRequest);
```

保存 `UploadResult` 的 `providerName`、`bucketName` 和 `objectKey`，后续下载、复制和删除使用这次返回的位置。先 `supports(capability)` 再做可选操作。`list` 每页最多 20 条，调用方用 `continuationToken` 有界翻页。`batchDelete` 只给出成功数量，部分成功要逐对象核查。

`createToken` 把授权限制在指定对象、10 MiB 和 60 秒内。浏览器上传完成后再 `head` 核对位置、大小、类型和业务归属，然后才绑定业务记录。分片按发起、准备分片地址、浏览器真实上传、用服务商返回的 ETag 完成的顺序调用；取消或确认失败时 abort。完成响应超时先核实对象，不盲目重传或中止。对象存储成功而业务记录失败时做补偿，数据库事务不能回滚对象。

可运行示例在 `peach-store-quickstart`。LOCAL 使用真实目录；云端 Provider 准备账号、bucket 和授权。签名 URL 和直传 token 不写入日志。

## Provider 扩展

新增 provider 至少需要：

- 实现 `StorageProvider`。
- 实现 `StorageProviderFactory`。
- 在 `META-INF/services/com.peach.storage.spi.StorageProviderFactory` 注册 factory。
- 补齐 `StorageType`、配置校验和能力声明。
- 为路径校验、配置校验和主要操作补测试。

**SDK 递归降级操作资源约束：** `StorageProviderSupport.copy/move` 的目录递归模式最多枚举 10000 个对象键，每页最多 1000 个；超额、分页结果缺失或游标不推进会明确报错，不会静默遗漏或者无限占用堆。仅接受源目录前缀下的对象；递归目标不能位于源目录内，校验发生在列表扫描之前。移动时源对象按最多 1000 条分批删除，任一批返回删除数量不足将报错并要求人工对账。跨云复制与删除非原子事务，实际大目录应使用业务分页作业或厂商原生迁移 API。

## 能力边界

- `objectKey` 是业务对象 key，统一使用 `/`，不要传本地绝对路径、URL 或包含 `..` 的越界路径。
- `copy`、`move`、`batchDelete` 不承诺分布式事务，调用方需要处理部分成功和补偿。
- LOCAL 的预签名 URL 是降级 URL。NAS 和 SFTP 仅有类型定义，当前模块未提供对应的独立 Provider 工厂。
- 对象存储 provider 的前端直传、分片上传能力以 `StorageCapability` 和具体实现为准。
- 密钥、签名 URL、前端直传 token 不允许完整写入日志。

## 构建与验证

```bash
mvn -f "peach-component/peach-storage/pom.xml" test
mvn -f "peach-component/peach-storage/pom.xml" clean package -DskipTests -Pdevelopment
mvn -pl peach-component/peach-storage -am clean package -DskipTests -Pdevelopment
```

## 排障指南

| 现象 | 检查点 | 处理方式 |
| --- | --- | --- |
| `StorageTemplate` 未注入 | 是否引入 `peach-store-starter`；`peach.storage.enabled` 是否开启 | 检查依赖和自动配置条件 |
| 启动时报 provider 配置错误 | `primary` 是否命中 `providers`；必填字段是否完整 | 对照 `StorageProperties` 补齐配置 |
| 路径越界异常 | `objectKey` 是否包含绝对路径或 `..` | 只传业务对象 key |
| 预签名或前端直传不可用 | provider 是否声明对应能力 | 检查 `StorageCapability` 和 provider 实现 |
| 批量删除部分失败 | provider 返回结果和业务补偿是否处理 | 记录失败对象并重试或人工处理 |


## 项目约定

- 后端文档统一遵循当前 peach-cloud 基线：Java 21、Spring Boot 3.5.4、Spring Cloud 2025.0.0、Spring Cloud Alibaba 2025.0.0.0。
- 前端文档仅适用于 peach-cloud-front，该目录是独立的 Vue 3 + Vite + TypeScript 工程，不属于 Maven reactor。
- 源码、脚本、SQL 和 Markdown 均保持 UTF-8 无 BOM；不要把 	arget/、.flattened-pom.xml、依赖缓存或 IDE 文件写入源码结构。
- README 中的命令、类名、配置项和示例必须能从当前仓库验证；不得写入真实密钥、token、私钥、生产密码、签名 URL 或完整敏感报文。
