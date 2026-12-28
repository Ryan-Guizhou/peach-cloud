package com.peach.storage.quickstart.example;

import com.peach.enums.StorageCapability;
import com.peach.request.BatchDeleteObjectsRequest;
import com.peach.request.CopyObjectRequest;
import com.peach.request.ListObjectsRequest;
import com.peach.request.PresignedUrlRequest;
import com.peach.response.BatchDeleteResult;
import com.peach.response.CopyResult;
import com.peach.response.ListObjectsResult;
import com.peach.response.PresignedUrlResult;
import com.peach.storage.StorageTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 显式 Provider 路由、有限分页、复制、批量删除和短期下载授权示例。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Service
@RequiredArgsConstructor
public class StorageManagementExample {

    private final StorageTemplate storage;

    /**
     * 单页查询只读演示前缀；调用方使用返回的分页游标继续读取。
     *
     * @param provider 受控的 Provider 名称
     * @param continuationToken 上次返回的游标，首次为 null
     * @return 一页对象
     */
    public ListObjectsResult listPage(String provider, String continuationToken) {
        return storage.list(provider, ListObjectsRequest.builder().prefix("quickstart/")
                .maxKeys(20).continuationToken(continuationToken).build());
    }

    /**
     * 同 Provider 复制；拒绝覆盖，失败由调用方决定补偿，不宣称跨系统事务。
     *
     * @param provider 受控的 Provider 名称
     * @param sourceKey 已授权的源对象
     * @param targetKey 已授权的目标对象
     * @return 复制结果
     */
    public CopyResult copy(String provider, String sourceKey, String targetKey) {
        if (!storage.provider(provider).supports(StorageCapability.COPY)) {
            throw new IllegalArgumentException("Configured provider does not support copy");
        }
        return storage.copy(provider, CopyObjectRequest.builder().sourceObjectKey(sourceKey)
                .targetObjectKey(targetKey).overwrite(false).build());
    }

    /**
     * 有限批量删除；当前结果只有成功数量，部分成功不能据此更新全部业务记录。
     *
     * @param provider 受控的 Provider 名称
     * @param keys 已授权的对象 key，最多 20 个
     * @return 完整删除结果；数量不足时明确失败，需按对象复核
     */
    public BatchDeleteResult deleteBatch(String provider, List<String> keys) {
        if (keys == null || keys.isEmpty() || keys.size() > 20) {
            throw new IllegalArgumentException("Quickstart delete batch must contain 1 to 20 keys");
        }
        if (!storage.provider(provider).supports(StorageCapability.BATCH_DELETE)) {
            throw new IllegalArgumentException("Configured provider does not support batch delete");
        }
        BatchDeleteResult result = storage.batchDelete(provider,
                BatchDeleteObjectsRequest.builder().objectKeys(keys).build());
        if (result.getDeletedCount() != keys.size()) {
            throw new IllegalStateException("Batch delete partially completed; verify individual objects");
        }
        return result;
    }

    /**
     * 授权检查应由业务入口先完成；结果按凭据处理，不写日志。
     *
     * @param provider 受控的 Provider 名称
     * @param objectKey 已授权的对象 key
     * @return 有效期 60 秒的 GET 签名结果
     */
    public PresignedUrlResult downloadGrant(String provider, String objectKey) {
        if (!storage.provider(provider).supports(StorageCapability.PRESIGNED_GET_URL)) {
            throw new IllegalArgumentException("Configured provider does not support presigned downloads");
        }
        if (!storage.exists(provider, objectKey)) {
            throw new IllegalStateException("Requested quickstart object does not exist");
        }
        return storage.generatePresignedUrl(provider,
                PresignedUrlRequest.builder().objectKey(objectKey).expireSeconds(60L).build());
    }
}
