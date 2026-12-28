package com.peach.storage.quickstart.example;

import com.peach.content.UploadContent;
import com.peach.enums.StorageCapability;
import com.peach.request.DeleteObjectRequest;
import com.peach.request.MoveObjectRequest;
import com.peach.request.UploadObjectRequest;
import com.peach.response.InitiateMultipartUploadResult;
import com.peach.storage.StorageTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 管理操作与分片会话的真实 Provider 演示；只清理本次创建的精确对象。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageWorkflowExample {

    private final StorageTemplate storage;
    private final StorageManagementExample management;
    private final BrowserUploadExample browser;

    /**
     * 上传、复制、移动、有限分页和批量删除串联，失败后清理本次精确对象。
     *
     * @param provider Nacos 指定的 Provider
     */
    public void manage(String provider) {
        if (!storage.provider(provider).supports(StorageCapability.COPY)
                || !storage.provider(provider).supports(StorageCapability.MOVE)
                || !storage.provider(provider).supports(StorageCapability.BATCH_DELETE)) {
            throw new IllegalArgumentException("Management scenario requires COPY, MOVE and BATCH_DELETE");
        }
        String prefix = "quickstart/manage/" + UUID.randomUUID() + "/";
        List<String> keys = List.of(prefix + "source.txt", prefix + "copy.txt", prefix + "moved.txt");
        RuntimeException originalFailure = null;
        try {
            storage.upload(provider, UploadObjectRequest.builder().objectKey(keys.get(0))
                    .content(UploadContent.of("Peach management scenario", StandardCharsets.UTF_8))
                    .contentType("text/plain").build());
            if (!management.copy(provider, keys.get(0), keys.get(1)).isCopied()) {
                throw new IllegalStateException("Provider did not confirm the object copy");
            }
            if (!storage.move(provider, MoveObjectRequest.builder().sourceObjectKey(keys.get(1))
                    .targetObjectKey(keys.get(2)).overwrite(false).build()).isMoved()) {
                throw new IllegalStateException("Provider did not confirm the object move");
            }
            log.info("Management page fetched, count={}", management.listPage(provider, null).getItems().size());
            management.deleteBatch(provider, List.of(keys.get(0), keys.get(2)));
        } catch (RuntimeException ex) {
            originalFailure = ex;
            throw ex;
        } finally {
            cleanup(provider, keys, originalFailure);
        }
    }

    /**
     * 请求真实分片会话与上传地址后主动取消，不假装已上传字节或已完成合并。
     *
     * @param provider 支持 MULTIPART_UPLOAD 的 Provider
     */
    public void prepareAndAbortMultipart(String provider) {
        InitiateMultipartUploadResult session = browser.begin(provider,
                "quickstart/multipart/" + UUID.randomUUID() + ".bin");
        RuntimeException originalFailure = null;
        try {
            browser.prepare(session, 1);
            log.info("Multipart session and part URL prepared; cancelling the planning scenario");
        } catch (RuntimeException ex) {
            originalFailure = ex;
            throw ex;
        } finally {
            try {
                browser.abort(session);
            } catch (RuntimeException cleanupFailure) {
                if (originalFailure != null) {
                    originalFailure.addSuppressed(cleanupFailure);
                } else {
                    throw cleanupFailure;
                }
            }
        }
    }

    /**
     * 回收流程示例产生的存储对象。
     *
     * @param provider 服务提供者
     * @param keys 目标键集合
     * @param originalFailure 首次操作失败
     */
    private void cleanup(String provider, List<String> keys, RuntimeException originalFailure) {
        List<RuntimeException> failures = new ArrayList<>();
        for (String key : keys) {
            try {
                if (storage.exists(provider, key)) {
                    storage.delete(provider, DeleteObjectRequest.builder().objectKey(key).build());
                }
            } catch (RuntimeException ex) {
                failures.add(ex);
            }
        }
        if (originalFailure != null) {
            failures.forEach(originalFailure::addSuppressed);
        } else if (!failures.isEmpty()) {
            IllegalStateException failure = new IllegalStateException("Quickstart object cleanup failed");
            failures.forEach(failure::addSuppressed);
            throw failure;
        }
    }
}
