package com.peach.fileservice.service.impl;

import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.content.UploadContent;
import com.peach.fileservice.dao.IdentityFileDao;
import com.peach.fileservice.vo.FileDownloadUrlVO;
import com.peach.fileservice.vo.FileUploadVO;
import com.peach.request.UploadObjectRequest;
import com.peach.request.PresignedUrlRequest;
import com.peach.request.DeleteObjectRequest;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.service.MultiZoneStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 两个权限域共用的本人头像服务，物理路径和元数据独立于客户租户。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Service
@RequiredArgsConstructor
public class IdentityAvatarService {

    private final IdentityFileDao dao;

    private final MultiZoneStorage storage;

    @Value("${peach.file.identity-provider:}")
    private String provider;

    /**
     * 校验全局账号身份及头像文件限制，上传并登记头像。
     * @param file 待上传头像文件
     * @return 头像上传结果
     */
    @Transactional(rollbackFor = Exception.class)
    public FileUploadVO upload(MultipartFile file) {
        String userId = currentUser();
        if (provider.isBlank()) {
            throw new BusinessException("Identity storage provider is not configured");
        }
        if (file == null || file.isEmpty() || file.getSize() > 5L * 1024 * 1024
                || !("image/png".equals(file.getContentType()) || "image/jpeg".equals(file.getContentType())
                    || "image/webp".equals(file.getContentType()))) {
            throw new BusinessException("A PNG, JPEG or WebP avatar up to 5 MB is required");
        }
        String id = UniqueIdFacade.generateUuid();
        try (InputStream input = file.getInputStream()) {
            var uploaded = storage.upload(provider, UploadObjectRequest.builder()
                    .objectKey("identity/" + userId + "/" + id)
                    .content(UploadContent.of(input, file.getSize())).contentType(file.getContentType()).build());
            Map<String, Object> row = new HashMap<>();
            row.put("id", id);
            row.put("userId", userId);
            row.put("provider", uploaded.getProviderName());
            row.put("bucket", uploaded.getBucketName());
            row.put("objectKey", uploaded.getObjectKey());
            row.put("fileName", file.getOriginalFilename());
            row.put("size", file.getSize());
            row.put("now", DateUtil.nowTime());
            if (dao.insert(row) != 1) {
                throw new BusinessException("Identity file registration failed");
            }
            FileUploadVO result = new FileUploadVO();
            result.setFileId(id);
            result.setFileName(file.getOriginalFilename());
            result.setFileSize(file.getSize());
            result.setInstantUpload(false);
            result.setObjectReused(false);
            return result;
        } catch (IOException exception) {
            throw new BusinessException("Identity avatar upload failed");
        }
    }

    /**
     * 为当前账号所属头像生成短期签名访问地址。
     * @param id 头像文件标识
     * @return 包含有效期的签名地址
     */
    public FileDownloadUrlVO url(String id) {
        Map<String, Object> row = requireOwned(id, currentUser());
        var signed = storage.generatePresignedUrl((String) row.get("provider"), PresignedUrlRequest.builder()
                .bucketName((String) row.get("bucket")).objectKey((String) row.get("objectKey")).expireSeconds(60).build());
        FileDownloadUrlVO result = new FileDownloadUrlVO();
        result.setFileId(id);
        result.setUrl(signed.getUrl());
        result.setExpiresAt(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
                .format(signed.getExpiresAt()));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(String id) {
        deleteOwned(id, currentUser());
    }

    /** 后台补偿必须先由专用服务入口核验动作和目标账号。 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteOwned(String id, String userId) {
        Map<String, Object> row = dao.selectOwned(id, userId);
        if (row == null) {
            return;
        }
        storage.delete((String) row.get("provider"), DeleteObjectRequest.builder()
                .bucketName((String) row.get("bucket")).objectKey((String) row.get("objectKey")).build());
        dao.deleteOwned(id, userId, DateUtil.nowTime());
    }

    /**
     * 读取指定账号所属头像记录，不允许访问其他账号头像。
     * @param id 头像文件标识
     * @param userId 所属账号标识
     * @return 头像存储记录
     */
    private Map<String, Object> requireOwned(String id, String userId) {
        Map<String, Object> row = dao.selectOwned(id, userId);
        if (row == null) {
            throw new BusinessException("Identity avatar is not owned by the current account");
        }
        return row;
    }

    /**
     * 从可信安全上下文取得当前全局账号标识。
     * @return 当前账号标识
     */
    private String currentUser() {
        var actor = SecurityContextHolder.get();
        if (actor == null || actor.getUserId() == null) {
            throw new BusinessException("Verified global account required");
        }
        return actor.getUserId();
    }
}
