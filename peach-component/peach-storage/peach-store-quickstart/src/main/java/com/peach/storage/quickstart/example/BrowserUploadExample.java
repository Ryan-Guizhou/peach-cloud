package com.peach.storage.quickstart.example;

import com.peach.enums.StorageCapability;
import com.peach.request.AbortMultipartUploadRequest;
import com.peach.request.CompleteMultipartUploadRequest;
import com.peach.request.FrontendUploadTokenRequest;
import com.peach.request.InitiateMultipartUploadRequest;
import com.peach.request.UploadPartRequest;
import com.peach.response.CompleteMultipartUploadResult;
import com.peach.response.FrontendUploadTokenResult;
import com.peach.response.InitiateMultipartUploadResult;
import com.peach.response.UploadPartResult;
import com.peach.storage.StorageTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 浏览器直传和分片会话示例；调用方负责授权、保存会话归属以及上传实际字节。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Service
@RequiredArgsConstructor
public class BrowserUploadExample {

    private final StorageTemplate storage;

    /**
     * 申请限制大小和有效期的直传授权；结果不写日志，上传后需服务端核对对象。
     *
     * @param provider 已授权的 Provider
     * @param objectKey 已授权的演示对象 key
     * @return 60 秒有效、最多 10 MiB 的授权
     */
    public FrontendUploadTokenResult createToken(String provider, String objectKey) {
        requireKey(objectKey);
        requireCapability(provider, StorageCapability.FRONTEND_UPLOAD_TOKEN);
        return storage.createFrontendUploadToken(provider, FrontendUploadTokenRequest.builder()
                .objectKey(objectKey).expireSeconds(60L).maxSize(10L * 1024 * 1024).build());
    }

    /**
     * 创建分片会话；调用方将返回值与用户和业务对象绑定保存，不能信任客户端自报会话。
     *
     * @param provider 已授权的 Provider
     * @param objectKey 已授权的演示对象 key
     * @return 服务端会话定位
     */
    public InitiateMultipartUploadResult begin(String provider, String objectKey) {
        requireKey(objectKey);
        requireCapability(provider, StorageCapability.MULTIPART_UPLOAD);
        return storage.initiateMultipartUpload(provider, InitiateMultipartUploadRequest.builder()
                .objectKey(objectKey).contentType("application/octet-stream").build());
    }

    /**
     * 仅准备分片上传地址；浏览器实际 PUT 后保存服务商返回的 ETag。
     *
     * @param session 从服务端授权记录取得的会话
     * @param partNumber 分片序号，演示最多 100 片
     * @return 短期上传地址，不记录到日志
     */
    public UploadPartResult prepare(InitiateMultipartUploadResult session, int partNumber) {
        if (partNumber < 1 || partNumber > 100) {
            throw new IllegalArgumentException("Quickstart part number must be between 1 and 100");
        }
        return storage.prepareUploadPart(session.getProviderName(), UploadPartRequest.builder()
                .bucketName(session.getBucketName()).objectKey(session.getObjectKey())
                .uploadId(session.getUploadId()).partNumber(partNumber).expireSeconds(60L).build());
    }

    /**
     * 使用实际上传结果完成会话；网络结果未知时先核实对象，不盲目重建或中止。
     *
     * @param session 从服务端授权记录取得的会话
     * @param parts 实际上传的有序序号和 ETag，最多 100 个
     * @return 完成结果，调用方继续核对大小并绑定业务对象
     */
    public CompleteMultipartUploadResult complete(InitiateMultipartUploadResult session,
                                                 List<CompleteMultipartUploadRequest.Part> parts) {
        if (parts == null || parts.isEmpty() || parts.size() > 100) {
            throw new IllegalArgumentException("Quickstart multipart completion requires 1 to 100 parts");
        }
        return storage.completeMultipartUpload(session.getProviderName(), CompleteMultipartUploadRequest.builder()
                .bucketName(session.getBucketName()).objectKey(session.getObjectKey())
                .uploadId(session.getUploadId()).parts(parts).build());
    }

    /**
     * 明确取消或确认失败后中止；调用方负责持久化未完成会话并安排到期清理。
     *
     * @param session 从服务端授权记录取得的未完成会话
     */
    public void abort(InitiateMultipartUploadResult session) {
        storage.abortMultipartUpload(session.getProviderName(), AbortMultipartUploadRequest.builder()
                .bucketName(session.getBucketName()).objectKey(session.getObjectKey())
                .uploadId(session.getUploadId()).build());
    }

    /**
     * 校验存储实现支持直传所需能力。
     *
     * @param provider 服务提供者
     * @param capability 所需能力
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void requireCapability(String provider, StorageCapability capability) {
        if (!storage.provider(provider).supports(capability)) {
            throw new IllegalArgumentException("Configured provider does not support the requested upload capability");
        }
    }

    /**
     * 检查浏览器上传的目标键。
     *
     * @param key 业务键
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void requireKey(String key) {
        if (key == null || !key.startsWith("quickstart/") || key.contains("..")) {
            throw new IllegalArgumentException("Quickstart upload key must stay under quickstart/");
        }
    }
}
