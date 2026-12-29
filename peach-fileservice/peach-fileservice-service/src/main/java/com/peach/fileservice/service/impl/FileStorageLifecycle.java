package com.peach.fileservice.service.impl;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.fileservice.common.FileDomainConstant;
import com.peach.fileservice.dao.FileObjectDao;
import com.peach.fileservice.dao.FileRecordDao;
import com.peach.fileservice.dao.FileUploadSessionDao;
import com.peach.fileservice.entity.FileUploadSessionDO;
import com.peach.request.AbortMultipartUploadRequest;
import com.peach.request.DeleteObjectRequest;
import com.peach.service.MultiZoneStorage;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;

/**
 * 在单个对象或会话的事务中复核清理条件，远端未确认时保留待处理状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29 08:37
 */
@Service
@Validated
@RequiredArgsConstructor
public class FileStorageLifecycle {

    private final FileObjectDao objects;

    private final FileRecordDao records;

    private final MultiZoneStorage storage;

    private final FileUploadSessionDao sessions;

    /**
     * 在行锁内核验待删状态、引用和恢复期，远端确认删除后更新对象。
     *
     * @param orgId 文件所属机构标识
     * @param objectId 底层存储对象标识
     * @throws IllegalStateException 存储端未确认或状态更新失败
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void removeExpired(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String orgId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String objectId) {
        var object = objects.lockObject(orgId, objectId);
        String now = DateUtil.nowTime();
        if (object == null || !FileDomainConstant.StorageStatus.DELETE_PENDING.equals(object.getStorageStatus())
                || !Integer.valueOf(0).equals(object.getRefCount())
                || records.countProtectedRecords(orgId, objectId, now) != 0) {
            return;
        }
        delete(object.getStorageProvider(), object.getBucketName(), object.getObjectKey());
        if (objects.updateStorageStatus(objectId, FileDomainConstant.StorageStatus.DELETED,
                FileDomainConstant.LogicDelete.YES, now, FileDomainConstant.SYSTEM_OPERATOR) != 1) {
            throw new IllegalStateException("Storage object state changed during cleanup");
        }
    }

    /**
     * 复核会话到期时间并取消尚未完成的远端分片。
     *
     * @param orgId 文件所属机构标识
     * @param sessionId 分片上传会话标识
     * @throws IllegalStateException 远端未确认或会话状态已变化
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void expireSession(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String orgId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String sessionId) {
        var session = sessions.lockSession(orgId, sessionId);
        String now = DateUtil.nowTime();
        if (session == null || StringUtil.isBlank(session.getExpireTime()) || session.getExpireTime().compareTo(now) > 0
                || !(FileDomainConstant.SessionStatus.INITIATED.equals(session.getSessionStatus())
                || FileDomainConstant.SessionStatus.UPLOADING.equals(session.getSessionStatus()))) {
            return;
        }
        abort(session);
        if (sessions.updateSessionStatus(sessionId, FileDomainConstant.SessionStatus.EXPIRED,
                now, FileDomainConstant.SYSTEM_OPERATOR) != 1) {
            throw new IllegalStateException("Upload session state changed during cleanup");
        }
    }

    /** 取消后必须由存储端确认成功。 */
    /**
     * 远端已合并而业务事务已回滚时，独立提交失败状态，随后仅删除该会话的专用对象。
     *
     * @param orgId 上传机构
     * @param sessionId 已合并的分片会话
     * @throws IllegalStateException 状态更新失败或远端未确认删除
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED,
            rollbackFor = Exception.class)
    public void failCompletedUpload(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String orgId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String sessionId) {
        var session = sessions.lockSession(orgId, sessionId);
        if (session == null || FileDomainConstant.SessionStatus.COMPLETED.equals(session.getSessionStatus())) {
            return;
        }
        if (sessions.updateSessionStatus(sessionId, FileDomainConstant.SessionStatus.FAILED,
                DateUtil.nowTime(), FileDomainConstant.SYSTEM_OPERATOR) != 1) {
            throw new IllegalStateException("Upload failure transition rejected");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delete(session.getStorageProvider(), session.getBucketName(), session.getObjectKey());
            }
        });
    }

    /**
     * 取消指定存储提供方上的分片任务，拒绝未确认的结果。
     *
     * @param session 包含存储位置和上传标识的会话
     * @throws IllegalStateException 取消操作未获确认
     */
    void abort(FileUploadSessionDO session) {
        var request = AbortMultipartUploadRequest.builder().bucketName(session.getBucketName())
                .objectKey(session.getObjectKey()).uploadId(session.getUploadId()).build();
        var result = StringUtil.isBlank(session.getStorageProvider())
                ? storage.abortMultipartUpload(request)
                : storage.abortMultipartUpload(session.getStorageProvider(), request);
        if (result == null || !result.isAborted()) {
            throw new IllegalStateException("Multipart abort not confirmed");
        }
    }

    /**
     * 从原存储位置删除对象并核对结果。
     *
     * @param provider 存储提供方，空值使用默认提供方
     * @param bucket 存储桶
     * @param key 对象路径
     * @throws IllegalStateException 删除操作未获确认
     */
    void delete(String provider, String bucket, String key) {
        var request = DeleteObjectRequest.builder().bucketName(bucket).objectKey(key).build();
        var result = StringUtil.isBlank(provider) ? storage.delete(request) : storage.delete(provider, request);
        if (result == null || !result.isDeleted()) {
            throw new IllegalStateException("Storage deletion not confirmed");
        }
    }
}
