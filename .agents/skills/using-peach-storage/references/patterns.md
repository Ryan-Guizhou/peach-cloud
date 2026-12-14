# 存储接入样例

## 上传文本并保存对象定位

调用方依赖 peach-store-starter，构造器注入 com.peach.storage.StorageTemplate。使用 com.peach.request.UploadObjectRequest、com.peach.content.UploadContent、com.peach.enums.StorageContentType、com.peach.response.UploadResult 和 java.nio.charset.StandardCharsets。objectKey 为授权范围内的对象键，payload 为已知大小的文本。

```java
UploadResult uploaded = storageTemplate.upload(UploadObjectRequest.builder()
        .objectKey(objectKey)
        .content(UploadContent.of(payload, StandardCharsets.UTF_8))
        .contentType(StorageContentType.TEXT_PLAIN_UTF8)
        .build());
return uploaded;
```

业务方法返回 UploadResult，调用方保存 getProviderName()、getBucketName() 与 getObjectKey()，供后续定位对象。对象成功而业务记录失败时，按业务约定清理或补偿。

## 下载与资源关闭

使用 com.peach.request.DownloadObjectRequest 和 java.io.InputStream。outputStream 由调用方提供与管理。以下为档案下载方法体，providerName、bucketName 和 objectKey 从授权通过的业务记录取得。上传时从结果保存这些定位字段，下载时沿用。所在方法声明 IOException 或按项目异常约定处理。

```java
try (InputStream input = storageTemplate.download(providerName, DownloadObjectRequest.builder()
        .bucketName(bucketName)
        .objectKey(objectKey)
        .build())) {
    input.transferTo(outputStream);
}
```

授权或定位失败在打开流前处理。传输失败通过调用方已有下载契约报告，已流出的部分字节不能撤回。代码关闭存储输入流，调用方继续管理输出流。业务显式固定默认路由时才省略 providerName。

## 临时下载地址与能力判断

以下是根据当前接口编写的方法片段，所在方法返回 com.peach.response.PresignedUrlResult。使用 com.peach.request.PresignedUrlRequest、com.peach.enums.StorageCapability；providerName/objectKey 来自已授权的对象记录，expireSeconds 是业务校验后的正数有效期。

```java
if (!storageTemplate.provider(providerName).supports(StorageCapability.PRESIGNED_GET_URL)) {
    throw new IllegalStateException("Storage provider does not support presigned download URLs");
}
return storageTemplate.generatePresignedUrl(providerName, PresignedUrlRequest.builder()
        .objectKey(objectKey)
        .expireSeconds(expireSeconds)
        .build());
```

业务接口应按既有异常契约映射不支持的能力；不擅自返回公开永久地址。调用方使用结果中的 getUrl()/getExpiresAt()，签名 URL 具有访问能力，不进入诊断日志或长期持久化。

| 场景 | 当前接口与后续处理 |
| --- | --- |
| 浏览器直传 | createFrontendUploadToken；先检查 FRONTEND_UPLOAD_TOKEN，限制范围和有效期，上传完成后由服务端核对对象与业务归属 |
| 大文件分片 | initiateMultipartUpload → prepareUploadPart → 调用方实际上传分片 → completeMultipartUpload；prepare 仅准备上传地址，先检查 MULTIPART_UPLOAD，保留 uploadId、分片序号与实际上传的 ETag，失败按契约 abortMultipartUpload |
| 批量删除 | batchDelete 的 BatchDeleteResult；当前结果只提供成功数量；部分成功需按对象复核，不能据此更新所有业务记录 |
| 上传流 | 使用 UploadContent/流重载并核对所有权和 contentLength；不把未知大小文件整体读入内存 |

可选能力以目标 provider 的 supports/capabilities 与具体实现共同确定；模板提供方法并不代表所有 provider 均支持。

## 路由管理与浏览器上传的完整实现

StorageManagementExample 展示显式 provider、有限分页、能力判断、复制、批量部分失败与短期签名结果；签名不记日志，授权由业务入口完成。

BrowserUploadExample 覆盖 createToken、begin、prepare、complete、abort。创建会话后将 provider、bucket、objectKey、uploadId 与业务用户绑定持久化；prepare 仅返回上传地址，浏览器实际上传后保存 ETag。完成请求使用服务端会话和真实分片结果；网络结果未知时先核实对象，明确失败/取消或到期后清理未完成会话。LOCAL 不支持的能力需要选择真正支持的 Provider，不用 Mock 假装实现。
