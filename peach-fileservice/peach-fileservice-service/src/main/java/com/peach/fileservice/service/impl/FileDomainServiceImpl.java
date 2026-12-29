package com.peach.fileservice.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.audit.AuditContext;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.exception.LockException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.content.UploadContent;
import com.peach.fileservice.common.FileDomainConstant;
import com.peach.fileservice.common.util.FileDigestUtils;
import com.peach.fileservice.config.FileDomainProperties;
import com.peach.fileservice.dao.FileObjectDao;
import com.peach.fileservice.dao.FileRecordDao;
import com.peach.fileservice.dao.FileUploadSessionDao;
import com.peach.fileservice.dto.FileExternalUploadDTO;
import com.peach.fileservice.dto.FileMultipartCompleteDTO;
import com.peach.fileservice.dto.FileMultipartCompletePartDTO;
import com.peach.fileservice.dto.FileMultipartInitDTO;
import com.peach.fileservice.dto.FileMultipartPartUrlDTO;
import com.peach.fileservice.dto.FileUploadCheckDTO;
import com.peach.fileservice.entity.FileObjectDO;
import com.peach.fileservice.entity.FileRecordDO;
import com.peach.fileservice.entity.FileUploadSessionDO;
import com.peach.fileservice.qo.FileQueryQO;
import com.peach.fileservice.service.IFileDomainService;
import com.peach.fileservice.vo.FileDigestVO;
import com.peach.fileservice.vo.FileDownloadUrlVO;
import com.peach.fileservice.vo.FileExternalFileVO;
import com.peach.fileservice.vo.FileMultipartInitVO;
import com.peach.fileservice.vo.FileMultipartPartVO;
import com.peach.fileservice.vo.FileObjectVO;
import com.peach.fileservice.vo.FileRecordVO;
import com.peach.fileservice.vo.FileUploadCheckVO;
import com.peach.fileservice.vo.FileUploadSessionVO;
import com.peach.fileservice.vo.FileUploadVO;
import com.peach.redission.distrbutedlock.annoation.DistrbutedLock;
import com.peach.redission.distrbutedlock.locker.LockType;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.redission.distrbutedlock.support.LockScope;
import com.peach.request.CompleteMultipartUploadRequest;
import com.peach.request.DownloadObjectRequest;
import com.peach.request.InitiateMultipartUploadRequest;
import com.peach.request.PresignedUrlRequest;
import com.peach.request.UploadObjectRequest;
import com.peach.request.UploadPartRequest;
import com.peach.response.CompleteMultipartUploadResult;
import com.peach.response.InitiateMultipartUploadResult;
import com.peach.response.PresignedUrlResult;
import com.peach.response.UploadPartResult;
import com.peach.response.UploadResult;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import com.peach.service.MultiZoneStorage;
import io.micrometer.core.instrument.Metrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;


/**
 * 按机构隔离文件记录，在内容、会话和对象锁内完成上传复用、分片合并、恢复与过期清理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class FileDomainServiceImpl implements IFileDomainService {

    /**
     * 文件时间字段的格式化规则。
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(DateUtil.TIME_PATTERN);

    private final FileObjectDao fileObjectDao;

    private final FileRecordDao fileRecordDao;

    private final DistributedLockTemplate locks;

    private final FileStorageLifecycle lifecycle;

    private final MultiZoneStorage multiZoneStorage;

    private final FileDomainProperties fileDomainProperties;

    private final ObjectProvider<IFileDomainService> self;

    private final FileUploadSessionDao fileUploadSessionDao;

    @Override
    public FileDigestVO calculateSha256(MultipartFile file) {
        FileDigestVO result = new FileDigestVO();
        result.setAlgorithm(FileDomainConstant.DIGEST_SHA256_ALGORITHM);
        result.setSha256(FileDigestUtils.sha256(file));
        result.setFileSize(file.getSize());
        return result;
    }

    @Override
    public FileUploadVO uploadExternal(FileExternalUploadDTO data, MultipartFile file) {
        ThrowUtil.throwIf(
                data == null,
                new IllegalArgumentException("upload data is null"));
        UploadPolicy.check(file);
        FileUploadCheckDTO check = new FileUploadCheckDTO();
        check.setSha256(FileDigestUtils.sha256(file));
        check.setFileSize(file.getSize());
        check.setFileName(resolveFileName(file));
        check.setDisplayName(data.getDisplayName());
        check.setContentType(data.getContentType());
        check.setBizType(data.getBizType());
        check.setBizId(data.getBizId());
        check.setBizTag(data.getBizTag());
        check.setRemark(data.getRemark());
        check.setStorageProvider(data.getStorageProvider());
        return self.getObject().upload(check, file);
    }

    @Override
    public FileExternalFileVO selectExternalByFileId(String fileId) {
        FileRecordVO source = selectByFileId(fileId);
        if (source == null) {
            return null;
        }
        FileExternalFileVO result = new FileExternalFileVO();
        result.setFileId(source.getFileId());
        result.setFileName(source.getFileName());
        result.setDisplayName(source.getDisplayName());
        result.setContentType(source.getContentType());
        result.setFileSize(source.getFileSize());
        result.setFileStatus(source.getFileStatus());
        return result;
    }

    private String resolveFileName(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        return StringUtil.isBlank(fileName) ? FileDomainConstant.DEFAULT_FILE_NAME : fileName;
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "file-content", scoped = true,
            keys = {"#p0?.sha256?.toLowerCase(T(java.util.Locale).ROOT)", "#p0?.fileSize"},
            lockType = LockType.REENTRANT, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public FileUploadCheckVO uploadCheck(FileUploadCheckDTO data) {
        validateCheckData(data);
        FileObjectVO objectVO = fileObjectDao.selectActiveBySha256AndSize(requireOrgId(), data.getSha256(), data.getFileSize());
        FileUploadCheckVO result = new FileUploadCheckVO();
        if (objectVO == null) {
            result.setInstantUpload(Boolean.FALSE);
            result.setObjectReused(Boolean.FALSE);
            return result;
        }
        FileRecordDO recordDO = buildFileRecord(data, objectVO.getObjectId(), data.getFileSize());
        fileRecordDao.insert(recordDO);
        requireUpdated(fileObjectDao.increaseRefCount(objectVO.getObjectId(), 1, DateUtil.nowTime(), currentOperator()));
        result.setInstantUpload(Boolean.TRUE);
        result.setObjectReused(Boolean.TRUE);
        result.setFileId(recordDO.getFileId());
        return result;
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "file-content", scoped = true,
            keys = {"#p0?.sha256?.toLowerCase(T(java.util.Locale).ROOT)", "#p0?.fileSize"},
            lockType = LockType.REENTRANT, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public FileUploadVO upload(FileUploadCheckDTO data, MultipartFile file) {
        validateCheckData(data);
        UploadPolicy.check(file);
        if (data.getFileSize() != null && file.getSize() != data.getFileSize()) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_MISMATCH);
        }
        byte[] bytes = readFileBytes(file);
        verifyDigest(data, bytes);
        FileObjectVO objectVO = fileObjectDao.selectActiveBySha256AndSize(requireOrgId(), data.getSha256(), data.getFileSize());
        if (objectVO != null) {
            return createRecordFromExistingObject(data, objectVO);
        }
        String objectId = UniqueIdFacade.nextId();
        String fileId = UniqueIdFacade.nextId();
        String objectKey = buildObjectKey(data.getBizType(), data.getFileName());
        UploadObjectRequest request = UploadObjectRequest.builder()
                .bucketName(null)
                .objectKey(objectKey)
                .content(UploadContent.of(bytes))
                .contentType(resolveContentType(data.getContentType(), file.getContentType()))
                .build();
        UploadResult uploadResult = uploadObject(resolveProvider(data.getStorageProvider()), request);
        onRollback(objectId, () -> lifecycle.delete(uploadResult.getProviderName(),
                uploadResult.getBucketName(), uploadResult.getObjectKey()));
        FileObjectDO objectDO = buildFileObject(data, objectId, uploadResult, file.getOriginalFilename());
        FileRecordDO recordDO = buildFileRecord(data, objectId, data.getFileSize());
        recordDO.setFileId(fileId);
        fileObjectDao.insert(objectDO);
        fileRecordDao.insert(recordDO);
        FileUploadVO result = new FileUploadVO();
        result.setFileId(fileId);
        result.setInstantUpload(Boolean.FALSE);
        result.setObjectReused(Boolean.FALSE);
        result.setFileName(recordDO.getFileName());
        result.setFileSize(recordDO.getFileSize());
        return result;
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "file-content", scoped = true,
            keys = {"#p0?.sha256?.toLowerCase(T(java.util.Locale).ROOT)", "#p0?.fileSize"},
            lockType = LockType.REENTRANT, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public FileMultipartInitVO initMultipartUpload(FileMultipartInitDTO data) {
        validateCheckData(data);
        FileObjectVO objectVO = fileObjectDao.selectActiveBySha256AndSize(requireOrgId(), data.getSha256(), data.getFileSize());
        if (objectVO != null) {
            FileUploadVO uploadVO = createRecordFromExistingObject(data, objectVO);
            FileMultipartInitVO result = new FileMultipartInitVO();
            result.setInstantUpload(Boolean.TRUE);
            result.setFileId(uploadVO.getFileId());
            return result;
        }
        String sessionId = UniqueIdFacade.nextId();
        String fileId = UniqueIdFacade.nextId();
        String objectId = UniqueIdFacade.nextId();
        String objectKey = buildObjectKey(data.getBizType(), data.getFileName());
        String providerName = resolveProvider(data.getStorageProvider());
        InitiateMultipartUploadResult initiateResult = initiateMultipart(providerName, objectKey,
                resolveContentType(data.getContentType(), null));

        FileUploadSessionDO sessionDO = new FileUploadSessionDO();
        sessionDO.setSessionId(sessionId);
        sessionDO.setFileId(fileId);
        sessionDO.setObjectId(objectId);
        sessionDO.setHashSha256(data.getSha256());
        sessionDO.setHashMd5(data.getMd5());
        sessionDO.setFileSize(data.getFileSize());
        sessionDO.setFileName(data.getFileName());
        sessionDO.setDisplayName(data.getDisplayName());
        sessionDO.setContentType(resolveContentType(data.getContentType(), null));
        sessionDO.setBizType(data.getBizType());
        sessionDO.setBizId(data.getBizId());
        sessionDO.setBizTag(data.getBizTag());
        sessionDO.setRemark(data.getRemark());
        sessionDO.setStorageProvider(initiateResult.getProviderName());
        sessionDO.setBucketName(initiateResult.getBucketName());
        sessionDO.setObjectKey(initiateResult.getObjectKey());
        sessionDO.setUploadId(initiateResult.getUploadId());
        sessionDO.setSessionStatus(FileDomainConstant.SessionStatus.INITIATED);
        sessionDO.setExpireTime(format(LocalDateTime.now(ZoneId.systemDefault()).plusMinutes(fileDomainProperties.getUploadSessionExpireMinutes())));
        sessionDO.setIsDelete(FileDomainConstant.LogicDelete.NO);
        sessionDO.fillCreateTime();
        onRollback(sessionId, () -> lifecycle.abort(sessionDO));
        fileUploadSessionDao.insert(sessionDO);

        FileMultipartInitVO result = new FileMultipartInitVO();
        result.setInstantUpload(Boolean.FALSE);
        result.setFileId(fileId);
        result.setSessionId(sessionId);
        result.setUploadId(initiateResult.getUploadId());
        result.setProviderName(initiateResult.getProviderName());
        result.setBucketName(initiateResult.getBucketName());
        result.setObjectKey(initiateResult.getObjectKey());
        result.setExpiresAt(sessionDO.getExpireTime());
        return result;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "file-session", keys = "#p0?.sessionId", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public FileMultipartPartVO prepareMultipartPart(FileMultipartPartUrlDTO data) {
        FileUploadSessionVO sessionVO = requireActiveSession(data.getSessionId());
        UploadPartResult uploadPartResult = preparePart(sessionVO, data.getPartNumber());
        if (FileDomainConstant.SessionStatus.INITIATED.equals(sessionVO.getSessionStatus())
                && fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(),
                FileDomainConstant.SessionStatus.UPLOADING, DateUtil.nowTime(), currentOperator()) != 1
                && !FileDomainConstant.SessionStatus.UPLOADING.equals(
                requireSession(sessionVO.getSessionId(), true).getSessionStatus())) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SESSION);
        }
        FileMultipartPartVO result = new FileMultipartPartVO();
        result.setSessionId(sessionVO.getSessionId());
        result.setUploadId(sessionVO.getUploadId());
        result.setPartNumber(uploadPartResult.getPartNumber());
        result.setUploadUrl(uploadPartResult.getUrl());
        result.setExpiresAt(format(uploadPartResult.getExpiresAt()));
        return result;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "file-session", keys = "#p0?.sessionId", scoped = true,
            lockType = LockType.WRITE, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public FileUploadVO completeMultipartUpload(FileMultipartCompleteDTO data) {
        FileUploadSessionVO sessionVO = requireSession(data.getSessionId(), true);
        if (FileDomainConstant.SessionStatus.COMPLETED.equals(sessionVO.getSessionStatus())) {
            FileUploadVO result = new FileUploadVO();
            result.setFileId(sessionVO.getFileId());
            result.setInstantUpload(Boolean.FALSE);
            result.setObjectReused(Boolean.FALSE);
            result.setFileName(sessionVO.getFileName());
            result.setFileSize(sessionVO.getFileSize());
            return result;
        }
        ensureActiveSession(sessionVO);
        if (data.getParts().stream().map(FileMultipartCompletePartDTO::getPartNumber).distinct().count() != data.getParts().size()) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_PART);
        }
        String digestKey = LockScope.resource(requireOrgId(), sessionVO.getHashSha256().toLowerCase(Locale.ROOT),
                String.valueOf(sessionVO.getFileSize()));
        return locks.call("file-content", new String[]{digestKey}, LockType.REENTRANT,
                FileDomainConstant.LOCK_WAIT_SECONDS, TimeUnit.SECONDS,
                () -> finishMultipart(data, sessionVO));
    }

    /**
     * 在数据库明确回滚后补偿本次新建的远端资源，提交结果未知时仅告警，避免误删。
     *
     * @param id 本次生成的对象或会话标识
     * @param action 回滚后执行的清理动作
     */
    private void onRollback(String id, Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_UNKNOWN) {
                    log.error("Storage transaction outcome unknown, resourceId={}", id);
                } else if (status == STATUS_ROLLED_BACK) {
                    try {
                        action.run();
                    } catch (RuntimeException failure) {
                        log.error("Storage compensation failed, resourceId={}", id, DesensitizeUtil.forLog(failure));
                    }
                }
            }
        });
    }

    /**
     * 在内容锁内完成合并和摘要核验，复用已有对象或登记新对象。
     *
     * @param data 已校验的分片清单
     * @param sessionVO 当前用户锁定的上传会话
     * @return 本次完成生成的文件记录信息
     * @throws IllegalStateException 文件内容校验或存储确认失败
     * @throws IllegalArgumentException 会话状态已变化
     */
    private FileUploadVO finishMultipart(FileMultipartCompleteDTO data, FileUploadSessionVO sessionVO) {
        CompleteMultipartUploadResult completeResult = completeMultipart(sessionVO, data.getParts());
        onRollback(sessionVO.getSessionId(), () -> lifecycle.failCompletedUpload(
                sessionVO.getOrgId(), sessionVO.getSessionId()));
        verifyUploadedObjectDigest(sessionVO);
        FileObjectVO exists = fileObjectDao.selectActiveBySha256AndSize(requireOrgId(), sessionVO.getHashSha256(), sessionVO.getFileSize());
        FileUploadVO result;
        if (exists != null) {
            result = createRecordFromExistingSession(sessionVO, exists);
            lifecycle.delete(sessionVO.getStorageProvider(), sessionVO.getBucketName(), sessionVO.getObjectKey());
        } else {
            FileObjectDO objectDO = new FileObjectDO();
            objectDO.setObjectId(sessionVO.getObjectId());
            objectDO.setHashSha256(sessionVO.getHashSha256());
            objectDO.setHashMd5(sessionVO.getHashMd5());
            objectDO.setFileSize(sessionVO.getFileSize());
            objectDO.setStorageProvider(completeResult.getProviderName());
            objectDO.setBucketName(completeResult.getBucketName());
            objectDO.setObjectKey(completeResult.getObjectKey());
            objectDO.setOriginFileName(sessionVO.getFileName());
            objectDO.setContentType(sessionVO.getContentType());
            objectDO.setExtension(extractExtension(sessionVO.getFileName()));
            objectDO.setStorageStatus(FileDomainConstant.StorageStatus.ACTIVE);
            objectDO.setRefCount(1);
            objectDO.setUploadTime(DateUtil.nowTime());
            objectDO.setLastAccessTime(DateUtil.nowTime());
            objectDO.setIsDelete(FileDomainConstant.LogicDelete.NO);
            objectDO.fillCreateTime();
            objectDO.fillOrg(sessionVO.getOrgId());
            fileObjectDao.insert(objectDO);

            FileRecordDO recordDO = buildFileRecord(sessionVO, sessionVO.getObjectId(), sessionVO.getFileSize());
            recordDO.setFileId(sessionVO.getFileId());
            fileRecordDao.insert(recordDO);
            result = new FileUploadVO();
            result.setFileId(recordDO.getFileId());
            result.setInstantUpload(Boolean.FALSE);
            result.setObjectReused(Boolean.FALSE);
            result.setFileName(recordDO.getFileName());
            result.setFileSize(recordDO.getFileSize());
        }
        if (fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.COMPLETED,
                DateUtil.nowTime(), currentOperator()) != 1) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SESSION);
        }
        return result;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "file-session", keys = "#p0", scoped = true,
            lockType = LockType.WRITE, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void abortMultipartUpload(String sessionId) {
        FileUploadSessionVO sessionVO = requireSession(sessionId, true);
        if (FileDomainConstant.SessionStatus.COMPLETED.equals(sessionVO.getSessionStatus())
                || FileDomainConstant.SessionStatus.ABORTED.equals(sessionVO.getSessionStatus())) {
            return;
        }
        if (!FileDomainConstant.SessionStatus.INITIATED.equals(sessionVO.getSessionStatus())
                && !FileDomainConstant.SessionStatus.UPLOADING.equals(sessionVO.getSessionStatus())) {
            return;
        }
        lifecycle.abort(sessionVO);
        if (fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.ABORTED,
                DateUtil.nowTime(), currentOperator()) != 1) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SESSION);
        }
    }

    @Override
    public FileRecordVO selectByFileId(String fileId) {
        FileRecordVO record = fileRecordDao.selectDetailByFileId(fileId);
        return record != null && requireOrgId().equals(record.getOrgId()) ? record : null;
    }

    @Override
    public FileDownloadUrlVO getDownloadUrl(String fileId) {
        String objectId = requireActiveRecord(fileId).getObjectId();
        return locks.call("file-object", new String[]{LockScope.resource(requireOrgId(), objectId)}, LockType.READ,
                FileDomainConstant.LOCK_WAIT_SECONDS, TimeUnit.SECONDS, () -> downloadUrl(requireActiveRecord(fileId)));
    }

    /**
     * 在对象读锁内签发下载地址并更新访问时间。
     *
     * @param recordVO 已通过归属和状态校验的记录
     * @return 下载地址及有效期
     */
    private FileDownloadUrlVO downloadUrl(FileRecordVO recordVO) {
        String fileId = recordVO.getFileId();
        if ("USER_AVATAR".equals(recordVO.getBizType()) && "local".equalsIgnoreCase(recordVO.getStorageProvider())) {
            return localAvatar(recordVO);
        }
        PresignedUrlRequest request = PresignedUrlRequest.builder()
                .bucketName(recordVO.getBucketName())
                .objectKey(recordVO.getObjectKey())
                .expireSeconds(fileDomainProperties.getDownloadUrlExpireSeconds())
                .build();
        PresignedUrlResult urlResult = StringUtil.isBlank(recordVO.getStorageProvider())
                ? multiZoneStorage.generatePresignedUrl(request)
                : multiZoneStorage.generatePresignedUrl(recordVO.getStorageProvider(), request);
        FileDownloadUrlVO result = new FileDownloadUrlVO();
        result.setFileId(fileId);
        result.setUrl(urlResult.getUrl());
        result.setExpiresAt(format(urlResult.getExpiresAt()));
        touchObject(recordVO.getObjectId());
        return result;
    }

    @Override
    public PageResult<FileRecordVO> pageList(FileQueryQO qo) {
        qo.setOrgId(requireOrgId());
        PageInfo<FileRecordVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> fileRecordDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void logicalDelete(String fileId) {
        String objectId = requireRecord(fileId).getObjectId();
        locks.run("file-object", new String[]{LockScope.resource(requireOrgId(), objectId)}, LockType.WRITE,
                FileDomainConstant.LOCK_WAIT_SECONDS, TimeUnit.SECONDS, () -> logicalDeleteLocked(fileId, objectId));
    }

    /**
     * 持有对象写锁时重新校验记录并扣减引用，最后一份引用删除后进入待清理状态。
     *
     * @param fileId 文件记录标识
     * @param objectId 底层存储对象标识
     * @throws IllegalArgumentException 目标对象已不可用
     * @throws IllegalStateException 对象写入未命中
     */
    private void logicalDeleteLocked(String fileId, String objectId) {
        var object = fileObjectDao.lockObject(requireOrgId(), objectId);
        if (object == null || FileDomainConstant.StorageStatus.DELETED.equals(object.getStorageStatus())) {
            throw new IllegalArgumentException("file is unavailable");
        }
        FileRecordVO recordVO = requireRecord(fileId);
        if (!objectId.equals(recordVO.getObjectId())) {
            throw new IllegalArgumentException("file is unavailable");
        }
        if (FileDomainConstant.LogicDelete.YES.equals(recordVO.getIsDelete())) {
            return;
        }
        String now = DateUtil.nowTime();
        String expireTime = format(LocalDateTime.now(ZoneId.systemDefault()).plusDays(fileDomainProperties.getRetentionDays()));
        if (fileRecordDao.logicalDelete(fileId, FileDomainConstant.FileStatus.DELETED, now, expireTime,
                FileDomainConstant.LogicDelete.YES, now, currentOperator()) == 0) {
            return;
        }
        requireUpdated(fileObjectDao.decreaseRefCount(recordVO.getObjectId(), 1, now, currentOperator()));
        if (fileRecordDao.countActiveByObjectId(recordVO.getOrgId(), recordVO.getObjectId()) <= 0) {
            requireUpdated(fileObjectDao.updateStorageStatus(recordVO.getObjectId(),
                    FileDomainConstant.StorageStatus.DELETE_PENDING, FileDomainConstant.LogicDelete.NO,
                    now, currentOperator()));
        }
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void restore(String fileId) {
        String objectId = requireRecord(fileId).getObjectId();
        locks.run("file-object", new String[]{LockScope.resource(requireOrgId(), objectId)}, LockType.WRITE,
                FileDomainConstant.LOCK_WAIT_SECONDS, TimeUnit.SECONDS, () -> restoreLocked(fileId, objectId));
    }

    /**
     * 在恢复期限内恢复记录并补回对象引用，重复恢复不增加计数。
     *
     * @param fileId 文件记录标识
     * @param objectId 底层存储对象标识
     * @throws IllegalArgumentException 对象不可用或记录已过期
     * @throws IllegalStateException 对象写入未命中
     */
    private void restoreLocked(String fileId, String objectId) {
        var object = fileObjectDao.lockObject(requireOrgId(), objectId);
        if (object == null || FileDomainConstant.StorageStatus.DELETED.equals(object.getStorageStatus())) {
            throw new IllegalArgumentException("file is unavailable");
        }
        FileRecordVO recordVO = requireRecord(fileId);
        if (!objectId.equals(recordVO.getObjectId())) {
            throw new IllegalArgumentException("file is unavailable");
        }
        if (!FileDomainConstant.LogicDelete.YES.equals(recordVO.getIsDelete())) {
            return;
        }
        if (StringUtil.isNotBlank(recordVO.getExpireDeleteTime())
                && recordVO.getExpireDeleteTime().compareTo(DateUtil.nowTime()) < 0) {
            throw new IllegalArgumentException("file restore expired");
        }
        String now = DateUtil.nowTime();
        if (fileRecordDao.restoreByFileId(fileId, FileDomainConstant.FileStatus.ACTIVE,
                FileDomainConstant.LogicDelete.NO, now, currentOperator()) == 0) {
            return;
        }
        requireUpdated(fileObjectDao.increaseRefCount(recordVO.getObjectId(), 1, now, currentOperator()));
        if (!FileDomainConstant.StorageStatus.ACTIVE.equals(object.getStorageStatus())) {
            requireUpdated(fileObjectDao.updateStorageStatus(recordVO.getObjectId(),
                    FileDomainConstant.StorageStatus.ACTIVE, FileDomainConstant.LogicDelete.NO, now, currentOperator()));
        }
    }

    @Override
    public void cleanupExpiredDeletedFiles() {
        var seen = new HashSet<String>();
        for (var record : fileRecordDao.selectExpiredDeletedRecords(DateUtil.nowTime())) {
            if (seen.add(record.getObjectId())) {
                cleanup("file-object", record.getOrgId(), record.getObjectId(),
                        () -> lifecycle.removeExpired(record.getOrgId(), record.getObjectId()));
            }
        }
    }

    @Override
    public void cleanupExpiredUploadSessions() {
        for (var session : fileUploadSessionDao.selectExpiredSessions(DateUtil.nowTime())) {
            cleanup("file-session", session.getOrgId(), session.getSessionId(),
                    () -> lifecycle.expireSession(session.getOrgId(), session.getSessionId()));
        }
    }

    /**
     * 非阻塞获取单个资源的写锁，竞争失败或清理异常时保留记录供后续轮次处理。
     *
     * @param name 资源锁名称
     * @param orgId 文件所属机构标识
     * @param id 会话或对象标识
     * @param action 重新核验并执行清理的事务动作
     */
    private void cleanup(String name, String orgId, String id, Runnable action) {
        try {
            locks.run(name, new String[]{LockScope.resource(orgId, id)}, LockType.WRITE,
                    0, TimeUnit.SECONDS, action);
        } catch (LockException busy) {
            Metrics.counter("peach.storage.cleanup.deferred", "resource", name).increment();
            log.debug("Storage cleanup busy, resource={}, id={}", name, id);
        } catch (RuntimeException failure) {
            Metrics.counter("peach.storage.cleanup.deferred", "resource", name).increment();
            log.warn("Storage cleanup deferred, resource={}, id={}", name, id, DesensitizeUtil.forLog(failure));
        }
    }

    /**
     * 复用已有存储对象创建文件记录。
     *
     * @param data 业务数据
     * @param objectVO 存储对象信息
     * @return 复用上传结果
     */
    private FileUploadVO createRecordFromExistingObject(FileUploadCheckDTO data, FileObjectVO objectVO) {
        FileRecordDO recordDO = buildFileRecord(data, objectVO.getObjectId(), data.getFileSize());
        fileRecordDao.insert(recordDO);
        requireUpdated(fileObjectDao.increaseRefCount(objectVO.getObjectId(), 1, DateUtil.nowTime(), currentOperator()));
        FileUploadVO result = new FileUploadVO();
        result.setFileId(recordDO.getFileId());
        result.setInstantUpload(Boolean.TRUE);
        result.setObjectReused(Boolean.TRUE);
        result.setFileName(recordDO.getFileName());
        result.setFileSize(recordDO.getFileSize());
        return result;
    }

    /**
     * 根据上传会话登记文件记录。
     *
     * @param sessionVO 上传会话信息
     * @param objectVO 存储对象信息
     * @return 会话上传结果
     */
    private FileUploadVO createRecordFromExistingSession(FileUploadSessionVO sessionVO, FileObjectVO objectVO) {
        FileRecordDO recordDO = buildFileRecord(sessionVO, objectVO.getObjectId(), sessionVO.getFileSize());
        recordDO.setFileId(sessionVO.getFileId());
        fileRecordDao.insert(recordDO);
        requireUpdated(fileObjectDao.increaseRefCount(objectVO.getObjectId(), 1, DateUtil.nowTime(), currentOperator()));
        FileUploadVO result = new FileUploadVO();
        result.setFileId(recordDO.getFileId());
        result.setInstantUpload(Boolean.FALSE);
        result.setObjectReused(Boolean.TRUE);
        result.setFileName(recordDO.getFileName());
        result.setFileSize(recordDO.getFileSize());
        return result;
    }

    /**
     * 构造底层存储对象数据。
     *
     * @param data 业务数据
     * @param objectId 底层对象标识
     * @param uploadResult 上传结果
     * @param originFileName 原始名称
     * @return 存储对象记录
     */
    private FileObjectDO buildFileObject(FileUploadCheckDTO data, String objectId, UploadResult uploadResult,
                                         String originFileName) {
        FileObjectDO objectDO = new FileObjectDO();
        objectDO.setObjectId(objectId);
        objectDO.setHashSha256(data.getSha256());
        objectDO.setHashMd5(data.getMd5());
        objectDO.setFileSize(data.getFileSize());
        objectDO.setStorageProvider(uploadResult.getProviderName());
        objectDO.setBucketName(uploadResult.getBucketName());
        objectDO.setObjectKey(uploadResult.getObjectKey());
        objectDO.setOriginFileName(StringUtil.isNotBlank(originFileName) ? originFileName : data.getFileName());
        objectDO.setContentType(resolveContentType(data.getContentType(), null));
        objectDO.setExtension(extractExtension(data.getFileName()));
        objectDO.setStorageStatus(FileDomainConstant.StorageStatus.ACTIVE);
        objectDO.setRefCount(1);
        objectDO.setUploadTime(DateUtil.nowTime());
        objectDO.setLastAccessTime(DateUtil.nowTime());
        objectDO.setIsDelete(FileDomainConstant.LogicDelete.NO);
        objectDO.fillCreateTime();
        return objectDO;
    }

    /**
     * 组装业务文件记录。
     *
     * @param data 业务数据
     * @param objectId 底层对象标识
     * @param fileSize 文件字节数
     * @return 业务文件记录
     */
    private FileRecordDO buildFileRecord(FileUploadCheckDTO data, String objectId, Long fileSize) {
        FileRecordDO recordDO = new FileRecordDO();
        recordDO.setFileId(UniqueIdFacade.nextId());
        recordDO.setObjectId(objectId);
        recordDO.setBizType(data.getBizType());
        recordDO.setBizId(data.getBizId());
        recordDO.setBizTag(data.getBizTag());
        recordDO.setFileName(data.getFileName());
        recordDO.setDisplayName(StringUtil.isNotBlank(data.getDisplayName()) ? data.getDisplayName() : data.getFileName());
        recordDO.setContentType(data.getContentType());
        recordDO.setFileSize(fileSize);
        recordDO.setFileExt(extractExtension(data.getFileName()));
        recordDO.setFileStatus(FileDomainConstant.FileStatus.ACTIVE);
        recordDO.setRemark(data.getRemark());
        recordDO.setIsDelete(FileDomainConstant.LogicDelete.NO);
        recordDO.fillCreateTime();
        return recordDO;
    }

    /**
     * 根据上传信息填充文件记录。
     *
     * @param sessionVO 上传会话信息
     * @param objectId 底层对象标识
     * @param fileSize 文件字节数
     * @return 待保存的文件记录
     */
    private FileRecordDO buildFileRecord(FileUploadSessionVO sessionVO, String objectId, Long fileSize) {
        FileRecordDO recordDO = new FileRecordDO();
        recordDO.setFileId(UniqueIdFacade.nextId());
        recordDO.setObjectId(objectId);
        recordDO.setBizType(sessionVO.getBizType());
        recordDO.setBizId(sessionVO.getBizId());
        recordDO.setBizTag(sessionVO.getBizTag());
        recordDO.setFileName(sessionVO.getFileName());
        recordDO.setDisplayName(StringUtil.isNotBlank(sessionVO.getDisplayName()) ? sessionVO.getDisplayName() : sessionVO.getFileName());
        recordDO.setContentType(sessionVO.getContentType());
        recordDO.setFileSize(fileSize);
        recordDO.setFileExt(extractExtension(sessionVO.getFileName()));
        recordDO.setFileStatus(FileDomainConstant.FileStatus.ACTIVE);
        recordDO.setRemark(sessionVO.getRemark());
        recordDO.setIsDelete(FileDomainConstant.LogicDelete.NO);
            recordDO.fillCreateTime();
            recordDO.fillOrg(sessionVO.getOrgId());
        return recordDO;
    }

    /**
     * 校验文件检查参数。
     *
     * @param data 业务数据
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void validateCheckData(FileUploadCheckDTO data) {
        if (data == null) {
            throw new IllegalArgumentException("request data is empty");
        }
        if (StringUtil.isBlank(data.getSha256())) {
            throw new IllegalArgumentException("sha256 is empty");
        }
        if (data.getFileSize() == null || data.getFileSize() <= 0) {
            throw new IllegalArgumentException("file size is invalid");
        }
        UploadPolicy.checkName(data.getFileName());
        if (StringUtil.isBlank(data.getFileName())) {
            throw new IllegalArgumentException("file name is empty");
        }
        if (StringUtil.isBlank(data.getBizType())) {
            throw new IllegalArgumentException("biz type is empty");
        }
    }

    /**
     * 本地存储没有浏览器可用的签名地址，仅向头像所有者返回缩略图。
     */
    private FileDownloadUrlVO localAvatar(FileRecordVO record) {
        if (!"PROFILE_AVATAR".equals(record.getBizTag())
                || !requireOrgId().equals(record.getOrgId())
                || AuditContext.currentUserId().filter(id -> id.equals(record.getBizId())
                && id.equals(record.getCreatorId())).isEmpty()) {
            throw new IllegalArgumentException("Avatar is unavailable");
        }
        DownloadObjectRequest request = DownloadObjectRequest.builder()
                .bucketName(record.getBucketName()).objectKey(record.getObjectKey()).build();
        try (InputStream input = multiZoneStorage.download(record.getStorageProvider(), request)) {
            FileDownloadUrlVO result = new FileDownloadUrlVO();
            result.setFileId(record.getFileId());
            result.setUrl(AvatarPreview.encode(input));
            return result;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read avatar", exception);
        }
    }

    /**
     * 读取并核验当前机构的文件记录。
     *
     * @param fileId 文件标识
     * @return 当前机构的记录
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private FileRecordVO requireRecord(String fileId) {
        FileRecordVO recordVO = selectByFileId(fileId);
        if (recordVO == null) {
            throw new IllegalArgumentException("file not found");
        }
        return recordVO;
    }

    /**
     * 要求文件存在且可正常访问。
     *
     * @param fileId 文件标识
     * @return 可访问的文件记录
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private FileRecordVO requireActiveRecord(String fileId) {
        FileRecordVO recordVO = requireRecord(fileId);
        if (FileDomainConstant.LogicDelete.YES.equals(recordVO.getIsDelete())
                || !FileDomainConstant.FileStatus.ACTIVE.equals(recordVO.getFileStatus())) {
            throw new IllegalArgumentException("file is unavailable");
        }
        return recordVO;
    }

    /**
     * 核对会话所属机构和创建人，变更终态前读取并锁定最新记录。
     *
     * @param sessionId 分片上传会话标识
     * @param write 是否使用排他行锁
     * @return 当前用户持有的上传会话
     * @throws IllegalArgumentException 会话缺失或访问范围不匹配
     */
    private FileUploadSessionVO requireSession(String sessionId, boolean write) {
        FileUploadSessionVO sessionVO = write ? fileUploadSessionDao.lockSession(requireOrgId(), sessionId)
                : fileUploadSessionDao.selectById(sessionId);
        if (sessionVO == null || !requireOrgId().equals(sessionVO.getOrgId())
                || AuditContext.currentUserId().filter(id -> id.equals(sessionVO.getCreatorId())).isEmpty()) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SESSION);
        }
        return sessionVO;
    }

    /**
     * 获取可继续上传的会话。
     *
     * @param sessionId 会话标识
     * @return 有效上传会话
     */
    private FileUploadSessionVO requireActiveSession(String sessionId) {
        FileUploadSessionVO sessionVO = requireSession(sessionId, false);
        ensureActiveSession(sessionVO);
        return sessionVO;
    }

    /**
     * 检查会话状态和有效期。
     *
     * @param sessionVO 上传会话信息
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void ensureActiveSession(FileUploadSessionVO sessionVO) {
        boolean active = FileDomainConstant.SessionStatus.INITIATED.equals(sessionVO.getSessionStatus())
                || FileDomainConstant.SessionStatus.UPLOADING.equals(sessionVO.getSessionStatus());
        if (!active || FileDomainConstant.LogicDelete.YES.equals(sessionVO.getIsDelete())
                || (sessionVO.getExpireTime() != null && sessionVO.getExpireTime().compareTo(DateUtil.nowTime()) <= 0)) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SESSION);
        }
    }

    /**
     * 向存储实例写入上传对象。
     *
     * @param providerName 存储实例名称
     * @param request 请求参数
     * @return 存储写入结果
     */
    private UploadResult uploadObject(String providerName, UploadObjectRequest request) {
        if (StringUtil.isBlank(providerName)) {
            return multiZoneStorage.upload(request);
        }
        return multiZoneStorage.upload(providerName, request);
    }

    /**
     * 向存储端申请分片会话。
     *
     * @param providerName 存储实例名称
     * @param objectKey 对象键
     * @param contentType 媒体类型
     * @return 会话初始化结果
     */
    private InitiateMultipartUploadResult initiateMultipart(String providerName, String objectKey, String contentType) {
        InitiateMultipartUploadRequest request = InitiateMultipartUploadRequest.builder()
                .objectKey(objectKey)
                .contentType(contentType)
                .build();
        if (StringUtil.isBlank(providerName)) {
            return multiZoneStorage.initiateMultipartUpload(request);
        }
        return multiZoneStorage.initiateMultipartUpload(providerName, request);
    }

    /**
     * 准备待提交的分片信息。
     *
     * @param sessionVO 上传会话信息
     * @param partNumber 分片序号
     * @return 分片上传结果
     */
    private UploadPartResult preparePart(FileUploadSessionVO sessionVO, Integer partNumber) {
        UploadPartRequest request = UploadPartRequest.builder()
                .bucketName(sessionVO.getBucketName())
                .objectKey(sessionVO.getObjectKey())
                .uploadId(sessionVO.getUploadId())
                .partNumber(partNumber)
                .expireSeconds(fileDomainProperties.getPartUrlExpireSeconds())
                .build();
        if (StringUtil.isBlank(sessionVO.getStorageProvider())) {
            return multiZoneStorage.prepareUploadPart(request);
        }
        return multiZoneStorage.prepareUploadPart(sessionVO.getStorageProvider(), request);
    }

    /**
     * 提交分片清单并完成合并。
     *
     * @param sessionVO 上传会话信息
     * @param parts 分片清单
     * @return 合并结果
     */
    private CompleteMultipartUploadResult completeMultipart(FileUploadSessionVO sessionVO, List<FileMultipartCompletePartDTO> parts) {
        CompleteMultipartUploadRequest.Builder builder = CompleteMultipartUploadRequest.builder()
                .bucketName(sessionVO.getBucketName())
                .objectKey(sessionVO.getObjectKey())
                .uploadId(sessionVO.getUploadId());
        for (FileMultipartCompletePartDTO part : parts) {
            builder.addPart(part.getPartNumber(), part.getETag());
        }
        CompleteMultipartUploadRequest request = builder.build();
        if (StringUtil.isBlank(sessionVO.getStorageProvider())) {
            return multiZoneStorage.completeMultipartUpload(request);
        }
        return multiZoneStorage.completeMultipartUpload(sessionVO.getStorageProvider(), request);
    }

    /**
     * 比对文件内容与预期摘要。
     *
     * @param data 业务数据
     * @param bytes 原始字节
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void verifyDigest(FileUploadCheckDTO data, byte[] bytes) {
        String sha256 = digest(FileDomainConstant.DIGEST_SHA256_ALGORITHM, bytes);
        if (!data.getSha256().equalsIgnoreCase(sha256)) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_MISMATCH);
        }
        if (StringUtil.isNotBlank(data.getMd5())) {
            String md5 = digest(FileDomainConstant.DIGEST_MD5_ALGORITHM, bytes);
            if (!data.getMd5().equalsIgnoreCase(md5)) {
                throw new IllegalArgumentException(ValidationMessageKey.FILE_MISMATCH);
            }
        }
    }

    /**
     * 检查存储端上传结果与预期摘要。
     *
     * @param sessionVO 上传会话信息
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void verifyUploadedObjectDigest(FileUploadSessionVO sessionVO) {
        DownloadObjectRequest request = DownloadObjectRequest.builder()
                .bucketName(sessionVO.getBucketName())
                .objectKey(sessionVO.getObjectKey())
                .build();
        try (InputStream inputStream = StringUtil.isBlank(sessionVO.getStorageProvider())
                ? multiZoneStorage.download(request)
                : multiZoneStorage.download(sessionVO.getStorageProvider(), request)) {
            MessageDigest sha256 = MessageDigest.getInstance(FileDomainConstant.DIGEST_SHA256_ALGORITHM);
            byte[] buffer = new byte[FileDomainConstant.BUFFER_SIZE];
            int len;
            long total = 0L;
            while ((len = inputStream.read(buffer)) != -1) {
                sha256.update(buffer, 0, len);
                total += len;
            }
            String digest = toHex(sha256.digest());
            if (!sessionVO.getHashSha256().equalsIgnoreCase(digest)) {
                throw new IllegalStateException("uploaded object sha256 verify failed");
            }
            if (sessionVO.getFileSize() != null && !sessionVO.getFileSize().equals(total)) {
                throw new IllegalStateException("uploaded object size mismatch");
            }
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("multipart upload verification failed", ex);
        }
    }

    /**
     * 更新对象最近访问时间。
     *
     * @param objectId 底层对象标识
     */
    private void touchObject(String objectId) {
        FileObjectDO update = new FileObjectDO();
        update.setObjectId(objectId);
        update.setLastAccessTime(DateUtil.nowTime());
        update.setModifyTime(DateUtil.nowTime());
        update.setModifierId(currentOperator());
        fileObjectDao.updateById(update);
    }

    /**
     * 确定处理请求的存储提供者。
     *
     * @param providerName 存储实例名称
     * @return 选用的存储实例
     */
    private String resolveProvider(String providerName) {
        if (StringUtil.isNotBlank(providerName)) {
            return providerName;
        }
        if (StringUtil.isNotBlank(fileDomainProperties.getDefaultProvider())) {
            return fileDomainProperties.getDefaultProvider();
        }
        return null;
    }

    /**
     * 解析文件媒体类型及默认值。
     *
     * @param preferred 优先选项
     * @param fallback 回退值
     * @return 有效媒体类型
     */
    private String resolveContentType(String preferred, String fallback) {
        if (StringUtil.isNotBlank(preferred)) {
            return preferred;
        }
        if (StringUtil.isNotBlank(fallback)) {
            return fallback;
        }
        return FileDomainConstant.DEFAULT_CONTENT_TYPE;
    }

    /**
     * 按业务范围和日期生成对象键。
     *
     * @param bizType 业务类型
     * @param fileName 文件名称
     * @return 文件对象键
     */
    private String buildObjectKey(String bizType, String fileName) {
        String ext = extractExtension(fileName);
        String datePart = LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(FileDomainConstant.OBJECT_KEY_DATE_PATTERN));
        StringBuilder key = new StringBuilder();
        key.append(fileDomainProperties.getObjectKeyPrefix()).append(FileDomainConstant.OBJECT_KEY_SEPARATOR)
                .append(normalizePathSegment(bizType)).append(FileDomainConstant.OBJECT_KEY_SEPARATOR)
                .append(datePart).append(FileDomainConstant.OBJECT_KEY_SEPARATOR)
                .append(UniqueIdFacade.nextId());
        if (StringUtil.isNotBlank(ext)) {
            key.append(".").append(ext.toLowerCase(Locale.ROOT));
        }
        return key.toString();
    }

    private String normalizePathSegment(String value) {
        String source = StringUtil.isBlank(value) ? FileDomainConstant.DEFAULT_BIZ_TYPE : value;
        return source.replaceAll(FileDomainConstant.BIZ_TYPE_ALLOWED_PATTERN, "_");
    }

    /**
     * 提取原始文件名后缀。
     *
     * @param fileName 文件名称
     * @return 文件后缀
     */
    private String extractExtension(String fileName) {
        if (StringUtil.isBlank(fileName) || !fileName.contains(".")) {
            return null;
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }

    /**
     * 读取文件内容供后续校验。
     *
     * @param file 源文件
     * @return 文件字节
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private byte[] readFileBytes(MultipartFile file) {
        try {
            return file.getInputStream().readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("failed to read upload file bytes", ex);
        }
    }

    /**
     * 按指定算法计算文件指纹。
     *
     * @param algorithm 算法名称
     * @param bytes 原始字节
     * @return 文件摘要
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private String digest(String algorithm, byte[] bytes) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance(algorithm);
            messageDigest.update(bytes);
            return toHex(messageDigest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("digest algorithm not available: " + algorithm, ex);
        }
    }

    /**
     * 将摘要字节转为十六进制文本。
     *
     * @param bytes 原始字节
     * @return 十六进制表示
     */
    private String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format("%02x", value));
        }
        return builder.toString();
    }

    /**
     * 取得文件操作的审计身份。
     *
     * @return 操作者标识
     */
    private String currentOperator() {
        UserContext context = SecurityContextHolder.get();
        if (context == null || StringUtil.isBlank(context.getUserId())) {
            return FileDomainConstant.SYSTEM_OPERATOR;
        }
        return context.getUserId();
    }
    private String requireOrgId() {
        return AuditContext.requireOrgId();
    }

    private String format(LocalDateTime localDateTime) {
        return localDateTime.format(DATE_TIME_FORMATTER);
    }

    /**
     * 将时间格式化为文件记录使用的文本。
     *
     * @param instant 时间点
     * @return 格式化时间
     */
    private String format(Instant instant) {
        if (instant == null) {
            return null;
        }
        return DATE_TIME_FORMATTER.format(LocalDateTime.ofInstant(instant, ZoneId.systemDefault()));
    }

    /**
     * 核对物理对象写入结果，防止文件记录与引用计数部分提交。
     *
     * @param rows 实际更新行数
     * @throws IllegalStateException 更新未命中唯一对象
     */
    private void requireUpdated(int rows) {
        if (rows != 1) {
            throw new IllegalStateException("File object update rejected");
        }
    }
}
