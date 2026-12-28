package com.peach.fileservice.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.util.DateUtil;
import com.peach.common.audit.AuditContext;
import com.peach.common.util.StringUtil;
import com.peach.content.UploadContent;
import com.peach.fileservice.common.FileDomainConstant;
import com.peach.fileservice.config.FileDomainProperties;
import com.peach.fileservice.dao.FileObjectDao;
import com.peach.fileservice.dao.FileRecordDao;
import com.peach.fileservice.dao.FileUploadSessionDao;
import com.peach.fileservice.dto.FileMultipartCompleteDTO;
import com.peach.fileservice.dto.FileMultipartCompletePartDTO;
import com.peach.fileservice.dto.FileMultipartInitDTO;
import com.peach.fileservice.dto.FileMultipartPartUrlDTO;
import com.peach.fileservice.dto.FileExternalUploadDTO;
import com.peach.fileservice.dto.FileUploadCheckDTO;
import com.peach.fileservice.entity.FileObjectDO;
import com.peach.fileservice.entity.FileRecordDO;
import com.peach.fileservice.entity.FileUploadSessionDO;
import com.peach.fileservice.qo.FileQueryQO;
import com.peach.fileservice.service.IFileDomainService;
import com.peach.fileservice.vo.FileDownloadUrlVO;
import com.peach.fileservice.vo.FileDigestVO;
import com.peach.fileservice.vo.FileExternalFileVO;
import com.peach.fileservice.vo.FileMultipartInitVO;
import com.peach.fileservice.vo.FileMultipartPartVO;
import com.peach.fileservice.vo.FileObjectVO;
import com.peach.fileservice.vo.FileRecordVO;
import com.peach.fileservice.vo.FileUploadCheckVO;
import com.peach.fileservice.vo.FileUploadSessionVO;
import com.peach.fileservice.vo.FileUploadVO;
import com.peach.fileservice.common.util.FileDigestUtils;
import com.peach.request.AbortMultipartUploadRequest;
import com.peach.request.CompleteMultipartUploadRequest;
import com.peach.request.DeleteObjectRequest;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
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
import java.util.List;
import java.util.Locale;


/**
 * 文件Domain服务实现类。
 * 实现文件上传、下载、分片上传、文件管理等核心业务功能。
 * 主要特性包括：
 *
 * - 秒传检测：基于 SHA-256 和文件大小检测文件是否已存在，实现秒传
 * - 分片上传：支持大文件分片上传，提供预签名URL直传
 * - 逻辑删除：文件删除采用逻辑删除，支持在保留期内恢复
 * - 定时清理：定期物理删除过期文件和清理未完成会话
 * - 多存储支持：支持多种云存储服务（MinIO、OSS、COS、OBS等）
 * - 对象复用：相同内容的文件共享存储对象，节省存储空间
 *
 * 核心业务流程：
 *
 * - 上传前校验（秒传检测）
 * - 文件上传（简单上传或分片上传）
 * - 创建文件记录和文件对象
 * - 文件下载（生成预签名URL）
 * - 文件管理（查询、删除、恢复）
 * - 定时清理（过期文件和会话）
 *
 *
 * @see IFileDomainService
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileDomainServiceImpl implements IFileDomainService {

    /**
     * 文件时间字段的格式化规则。
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(DateUtil.TIME_PATTERN);

    private final FileObjectDao fileObjectDao;

    private final FileRecordDao fileRecordDao;

    private final FileUploadSessionDao fileUploadSessionDao;

    private final MultiZoneStorage multiZoneStorage;

    private final FileDomainProperties fileDomainProperties;

    private final ObjectProvider<IFileDomainService> self;

    @Override
    public FileDigestVO calculateSha256(MultipartFile file) {
        FileDigestVO result = new FileDigestVO();
        result.setAlgorithm(FileDomainConstant.DIGEST_SHA256_ALGORITHM);
        result.setSha256(FileDigestUtils.sha256(file));
        result.setFileSize(file.getSize());
        return result;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public FileUploadVO uploadExternal(FileExternalUploadDTO data, MultipartFile file) {
        if (data == null) {
            throw new IllegalArgumentException("upload data is null");
        }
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
        fileObjectDao.increaseRefCount(objectVO.getObjectId(), 1, DateUtil.nowTime(), currentOperator());
        result.setInstantUpload(Boolean.TRUE);
        result.setObjectReused(Boolean.TRUE);
        result.setFileId(recordDO.getFileId());
        return result;
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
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
    public FileMultipartPartVO prepareMultipartPart(FileMultipartPartUrlDTO data) {
        FileUploadSessionVO sessionVO = requireActiveSession(data.getSessionId());
        UploadPartResult uploadPartResult = preparePart(sessionVO, data.getPartNumber());
        fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.UPLOADING,
                DateUtil.nowTime(), currentOperator());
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
    public FileUploadVO completeMultipartUpload(FileMultipartCompleteDTO data) {
        FileUploadSessionVO sessionVO = requireSession(data.getSessionId());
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
        CompleteMultipartUploadResult completeResult = completeMultipart(sessionVO, data.getParts());
        verifyUploadedObjectDigest(sessionVO);
        FileObjectVO exists = fileObjectDao.selectActiveBySha256AndSize(requireOrgId(), sessionVO.getHashSha256(), sessionVO.getFileSize());
        FileUploadVO result;
        if (exists != null) {
            deletePhysicalObject(sessionVO.getStorageProvider(), sessionVO.getBucketName(), sessionVO.getObjectKey());
            result = createRecordFromExistingSession(sessionVO, exists);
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
        fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.COMPLETED,
                DateUtil.nowTime(), currentOperator());
        return result;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void abortMultipartUpload(String sessionId) {
        FileUploadSessionVO sessionVO = requireSession(sessionId);
        if (FileDomainConstant.SessionStatus.COMPLETED.equals(sessionVO.getSessionStatus())
                || FileDomainConstant.SessionStatus.ABORTED.equals(sessionVO.getSessionStatus())) {
            return;
        }
        AbortMultipartUploadRequest request = AbortMultipartUploadRequest.builder()
                .bucketName(sessionVO.getBucketName())
                .objectKey(sessionVO.getObjectKey())
                .uploadId(sessionVO.getUploadId())
                .build();
        if (StringUtil.isBlank(sessionVO.getStorageProvider())) {
            multiZoneStorage.abortMultipartUpload(request);
        } else {
            multiZoneStorage.abortMultipartUpload(sessionVO.getStorageProvider(), request);
        }
        fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.ABORTED,
                DateUtil.nowTime(), currentOperator());
    }

    @Override
    public FileRecordVO selectByFileId(String fileId) {
        FileRecordVO record = fileRecordDao.selectDetailByFileId(fileId);
        return record != null && requireOrgId().equals(record.getOrgId()) ? record : null;
    }

    @Override
    public FileDownloadUrlVO getDownloadUrl(String fileId) {
        FileRecordVO recordVO = requireActiveRecord(fileId);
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
        FileRecordVO recordVO = requireRecord(fileId);
        if (FileDomainConstant.LogicDelete.YES.equals(recordVO.getIsDelete())) {
            return;
        }
        String now = DateUtil.nowTime();
        String expireTime = format(LocalDateTime.now(ZoneId.systemDefault()).plusDays(fileDomainProperties.getRetentionDays()));
        if (fileRecordDao.logicalDelete(fileId, FileDomainConstant.FileStatus.DELETED, now, expireTime,
                FileDomainConstant.LogicDelete.YES, now, currentOperator()) == 0) {
            return;
        }
        fileObjectDao.decreaseRefCount(recordVO.getObjectId(), 1, now, currentOperator());
        if (fileRecordDao.countActiveByObjectId(recordVO.getOrgId(), recordVO.getObjectId()) <= 0) {
            fileObjectDao.updateStorageStatus(recordVO.getObjectId(), FileDomainConstant.StorageStatus.DELETE_PENDING,
                    FileDomainConstant.LogicDelete.NO, now, currentOperator());
        }
    }


    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void restore(String fileId) {
        FileRecordVO recordVO = requireRecord(fileId);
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
        fileObjectDao.increaseRefCount(recordVO.getObjectId(), 1, now, currentOperator());
        fileObjectDao.updateStorageStatus(recordVO.getObjectId(), FileDomainConstant.StorageStatus.ACTIVE,
                FileDomainConstant.LogicDelete.NO, now, currentOperator());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void cleanupExpiredDeletedFiles() {
        List<FileRecordVO> records = fileRecordDao.selectExpiredDeletedRecords(DateUtil.nowTime());
        for (FileRecordVO recordVO : records) {
            if (fileRecordDao.countActiveByObjectId(recordVO.getOrgId(), recordVO.getObjectId()) > 0) {
                continue;
            }
            deletePhysicalObject(recordVO.getStorageProvider(), recordVO.getBucketName(), recordVO.getObjectKey());
            fileObjectDao.updateStorageStatus(recordVO.getObjectId(), FileDomainConstant.StorageStatus.DELETED,
                    FileDomainConstant.LogicDelete.YES, DateUtil.nowTime(), FileDomainConstant.SYSTEM_OPERATOR);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void cleanupExpiredUploadSessions() {
        List<FileUploadSessionVO> sessions = fileUploadSessionDao.selectExpiredSessions(DateUtil.nowTime());
        for (FileUploadSessionVO sessionVO : sessions) {
            try {
                AbortMultipartUploadRequest request = AbortMultipartUploadRequest.builder()
                        .bucketName(sessionVO.getBucketName())
                        .objectKey(sessionVO.getObjectKey())
                        .uploadId(sessionVO.getUploadId())
                        .build();
                if (StringUtil.isBlank(sessionVO.getStorageProvider())) {
                    multiZoneStorage.abortMultipartUpload(request);
                } else {
                    multiZoneStorage.abortMultipartUpload(sessionVO.getStorageProvider(), request);
                }
            } catch (RuntimeException ex) {
                log.error("abort expired upload session failed, sessionId={}", sessionVO.getSessionId(), ex);
            }
            fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.EXPIRED,
                    DateUtil.nowTime(), FileDomainConstant.SYSTEM_OPERATOR);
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
        fileObjectDao.increaseRefCount(objectVO.getObjectId(), 1, DateUtil.nowTime(), currentOperator());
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
        fileObjectDao.increaseRefCount(objectVO.getObjectId(), 1, DateUtil.nowTime(), currentOperator());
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
     * 读取并核验分片上传会话。
     *
     * @param sessionId 会话标识
     * @return 目标会话
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private FileUploadSessionVO requireSession(String sessionId) {
        FileUploadSessionVO sessionVO = fileUploadSessionDao.selectById(sessionId);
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
        FileUploadSessionVO sessionVO = requireSession(sessionId);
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
        if (FileDomainConstant.SessionStatus.COMPLETED.equals(sessionVO.getSessionStatus())
                || FileDomainConstant.LogicDelete.YES.equals(sessionVO.getIsDelete())
                || (sessionVO.getExpireTime() != null && sessionVO.getExpireTime().compareTo(format(LocalDateTime.now())) <= 0)) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SESSION);
        }
        if (FileDomainConstant.SessionStatus.ABORTED.equals(sessionVO.getSessionStatus())
                || FileDomainConstant.SessionStatus.EXPIRED.equals(sessionVO.getSessionStatus())
                || FileDomainConstant.SessionStatus.FAILED.equals(sessionVO.getSessionStatus())) {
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
            fileUploadSessionDao.updateSessionStatus(sessionVO.getSessionId(), FileDomainConstant.SessionStatus.FAILED,
                    DateUtil.nowTime(), currentOperator());
            throw new IllegalStateException("multipart upload verification failed", ex);
        }
    }

    /**
     * 从指定实例清理物理对象。
     *
     * @param providerName 存储实例名称
     * @param bucketName 存储桶名称
     * @param objectKey 对象键
     */
    private void deletePhysicalObject(String providerName, String bucketName, String objectKey) {
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucketName(bucketName)
                .objectKey(objectKey)
                .build();
        if (StringUtil.isBlank(providerName)) {
            multiZoneStorage.delete(request);
        } else {
            multiZoneStorage.delete(providerName, request);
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
}
