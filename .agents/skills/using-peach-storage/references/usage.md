# Storage 配置、Provider 与用法导航

实际模块家族为 `peach-component/peach-storage`，接入 artifact 使用 `peach-store-starter`；不要根据家族名称猜测 artifactId。公共约束在 SKILL.md，本页仅用于定位。

## 业务接入

1. 调用方构造器注入 `StorageTemplate`，沿用业务已有的 provider 选择和对象键生成方式。
2. 上传时按业务归属确定对象键和内容流。下载时从已授权的业务记录解析对应的对象和 provider，读取完成后按接口约定关闭流。
3. 签名、直传、分片先查询目标 provider 的能力，再按相应请求模型传参。返回签名地址或凭证前核对调用方权限、范围与有效期。
4. 同时写业务记录与对象时，检查任一侧失败后的清理或重试路径。参考下方实际调用与样例确定成功条件。

上传成功后，从 `UploadResult` 保存业务后续定位对象所需的 providerName 与 objectKey。短期签名地址按请求生成。参考 `UploadDownloadExample.java` 的上传返回值处理和下载流关闭方式，示例中的小文本整体读取仅适用于已知大小的数据。

## 实现与排障

源码根：`peach-component/peach-storage/peach-store-autoconfigure/src/main/java/`。

| 当前目标 | 入口 | 核对内容 |
| --- | --- | --- |
| 默认/命名路由 | `com/peach/storage/StorageTemplate.java` | primary/provider 与命名参数重载，不自行创建厂商客户端 |
| 配置 | `com/peach/config/StorageProperties.java`、自动配置、metadata | 主 provider、命名 provider 与类型绑定；值以当前实现为准 |
| 新 provider | `StorageProviderFactory`、`StorageProvider`、registry 与 SPI | 启动校验、运行能力、实例创建和统一关闭各由谁负责 |
| 直传/分片/签名 | `StorageCapability`、请求模型、目标 provider | 能力声明、权限/过期、上传完成/中止与资源所有权 |
| 对象路径 | `StoragePathUtil`、请求和具体 provider 的解析路径 | 业务 key 与本地路径/URL 的区别、前缀隔离与越界拒绝 |
| 流式上传/下载 | Template 重载与 provider 实现 | 输入/输出流由谁关闭，大对象不整体读入内存 |
| 复制/移动/批量删除 | 当前返回模型和实现 | 部分失败、幂等与补偿，不把对象操作与 DB 视作同一事务 |

## 用法示例

`peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/` 下，上传下载查 `UploadDownloadExample.java`，元数据查 `HeadObjectExample.java`，删除查 `DeleteObjectExample.java`。默认示例不代表所有 provider 都具备相同能力。

只扩展目标 provider/契约相关资料；路径、配置和 capability 的事实从当前源码取证，不保存机器专属目录、厂商默认值或历史缺陷快照。
