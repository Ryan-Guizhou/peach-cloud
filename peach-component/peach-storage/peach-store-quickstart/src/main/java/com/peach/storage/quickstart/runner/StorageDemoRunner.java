package com.peach.storage.quickstart.runner;

import com.peach.response.DeleteResult;
import com.peach.response.ObjectInfo;
import com.peach.storage.quickstart.example.DeleteObjectExample;
import com.peach.storage.quickstart.example.HeadObjectExample;
import com.peach.storage.quickstart.example.UploadDownloadExample;
import com.peach.storage.quickstart.example.StorageWorkflowExample;
import com.peach.storage.quickstart.example.StorageManagementExample;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 启动后演示 LOCAL provider 的 upload/download、head 与 delete 闭环。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 19:00
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "quickstart.store.demo", name = "enabled", havingValue = "true", matchIfMissing = false)
public class StorageDemoRunner implements ApplicationRunner {

    /**
     * 读写往返测试的对象键。
     */
    static final String PUT_GET_KEY = "quickstart/demo/put-get.txt";
    /**
     * 元信息查询测试的对象键。
     */
    static final String HEAD_KEY = "quickstart/demo/head.txt";
    /**
     * 删除测试独占的对象键。
     */
    static final String DELETE_KEY = "quickstart/demo/delete.txt";
    /**
     * 读写一致性断言使用的原始内容。
     */
    static final String PUT_GET_PAYLOAD = "peach-store-put-get";
    /**
     * 查询元信息前写入的内容。
     */
    static final String HEAD_PAYLOAD = "peach-store-head";
    /**
     * 验证删除前写入的内容。
     */
    static final String DELETE_PAYLOAD = "peach-store-delete";

    private final UploadDownloadExample uploadDownloadExample;
    private final HeadObjectExample headObjectExample;
    private final DeleteObjectExample deleteObjectExample;
    private final StorageWorkflowExample workflows;
    private final StorageManagementExample management;
    private final String scenario;
    private final String provider;
    private final String objectKey;

    /**
     * 装配存储演示场景。
     *
     * @param uploadDownloadExample 读写示例
     * @param headObjectExample 元信息示例
     * @param deleteObjectExample 删除示例
     * @param workflows 工作流示例
     * @param management 管理示例
     * @param scenario 演示场景
     * @param provider 服务提供者
     * @param objectKey 对象键
     */
    public StorageDemoRunner(UploadDownloadExample uploadDownloadExample, HeadObjectExample headObjectExample,
                             DeleteObjectExample deleteObjectExample, StorageWorkflowExample workflows,
                             StorageManagementExample management,
                             @Value("${quickstart.store.demo.scenario:basic}") String scenario,
                             @Value("${quickstart.store.demo.provider:local}") String provider,
                             @Value("${quickstart.store.demo.object-key:quickstart/demo/put-get.txt}") String objectKey) {
        this.uploadDownloadExample = uploadDownloadExample;
        this.headObjectExample = headObjectExample;
        this.deleteObjectExample = deleteObjectExample;
        this.workflows = workflows;
        this.management = management;
        this.scenario = scenario;
        this.provider = provider;
        this.objectKey = objectKey;
    }

    @Override
    public void run(ApplicationArguments args) {
        switch (scenario) {
            case "basic" -> {
                runPutThenGet();
                runHead();
                runDelete();
            }
            case "manage" -> workflows.manage(provider);
            case "multipart-plan" -> workflows.prepareAndAbortMultipart(provider);
            case "presign" -> {
                management.downloadGrant(provider, objectKey);
                log.info("Download grant created; signed credentials are omitted from logs");
            }
            default -> throw new IllegalArgumentException("Unknown storage scenario: " + scenario);
        }
        log.info("Storage scenario completed, scenario={}", scenario);
    }

    /**
     * 演示写入后读取同一对象。
     *
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void runPutThenGet() {
        log.info("=== StorageTemplate upload/download demo ===");
        String downloaded = uploadDownloadExample.putThenGet(PUT_GET_KEY, PUT_GET_PAYLOAD);
        if (!PUT_GET_PAYLOAD.equals(downloaded)) {
            throw new IllegalStateException("putThenGet demo failed");
        }
        log.info("putThenGet demo ok, objectKey={}", PUT_GET_KEY);
    }

    /**
     * 演示读取已上传对象的元信息。
     *
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void runHead() {
        log.info("=== StorageTemplate head demo ===");
        ObjectInfo info = headObjectExample.uploadThenHead(HEAD_KEY, HEAD_PAYLOAD);
        long expected = HEAD_PAYLOAD.getBytes(StandardCharsets.UTF_8).length;
        if (info.getSize() != expected) {
            throw new IllegalStateException("head demo failed");
        }
        log.info("head demo ok, objectKey={}, size={}", HEAD_KEY, info.getSize());
    }

    /**
     * 演示删除并确认对象消失。
     *
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void runDelete() {
        log.info("=== StorageTemplate delete demo ===");
        DeleteResult deleted = deleteObjectExample.uploadThenDelete(DELETE_KEY, DELETE_PAYLOAD);
        if (!deleted.isDeleted()) {
            throw new IllegalStateException("delete demo failed");
        }
        log.info("delete demo ok, objectKey={}", DELETE_KEY);
    }
}
