package com.peach.fileservice.service.impl;

import com.peach.common.audit.AuditContext;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.config.StorageProperties;
import com.peach.content.UploadContent;
import com.peach.fileservice.common.FileDomainConstant;
import com.peach.fileservice.dao.CloudStorageInstanceDao;
import com.peach.fileservice.dto.CloudStorageListDTO;
import com.peach.fileservice.entity.CloudStorageInstanceDO;
import com.peach.fileservice.service.ICloudStorageBrowserService;
import com.peach.fileservice.vo.CloudStorageInstanceVO;
import com.peach.fileservice.vo.CloudStorageObjectNodeVO;
import com.peach.fileservice.vo.CloudStorageObjectPageVO;
import com.peach.fileservice.vo.CloudStorageUploadVO;
import com.peach.manager.CloudStorageManagerService;
import com.peach.redission.distrbutedlock.annoation.DistrbutedLock;
import com.peach.redission.distrbutedlock.locker.LockType;
import com.peach.request.DeleteObjectRequest;
import com.peach.request.DownloadObjectRequest;
import com.peach.request.ListObjectsRequest;
import com.peach.request.UploadObjectRequest;
import com.peach.response.ListObjectsResult;
import com.peach.response.ObjectInfo;
import com.peach.response.UploadResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * 云存储浏览器服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class CloudStorageBrowserServiceImpl implements ICloudStorageBrowserService {

    private final CloudStorageInstanceDao cloudStorageInstanceDao;

    private final CloudStorageManagerService cloudStorageManagerService;

    private final CloudStorageInstanceSupport cloudStorageInstanceSupport;

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public boolean bucketExists(String instanceId) {
        return cloudStorageManagerService.bucketExists(providerConfig(instanceId));
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public boolean objectExists(String instanceId, String objectKey) {
        return cloudStorageManagerService.objectExists(providerConfig(instanceId), objectKey);
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public CloudStorageObjectPageVO list(String instanceId, CloudStorageListDTO data) {
        CloudStorageInstanceVO instanceVO = requireEnabledInstance(instanceId);
        StorageProperties.StorageProvider providerConfig = cloudStorageInstanceSupport.toProviderConfig(toInstanceDO(instanceVO));
        ListObjectsRequest.Builder builder = ListObjectsRequest.builder()
                .maxKeys(data == null || data.getMaxKeys() == null ? 200 : data.getMaxKeys())
                .recursive(data != null && Boolean.TRUE.equals(data.getRecursive()));
        if (data != null && StringUtil.isNotBlank(data.getPath())) {
            builder.prefix(data.getPath());
        }
        if (data != null && StringUtil.isNotBlank(data.getContinuationToken())) {
            builder.continuationToken(data.getContinuationToken());
        }
        ListObjectsResult result = cloudStorageManagerService.list(providerConfig, builder.build());
        CloudStorageObjectPageVO pageVO = new CloudStorageObjectPageVO();
        pageVO.setInstanceId(instanceId);
        pageVO.setBucketName(instanceVO.getBucketName());
        pageVO.setPrefix(instanceVO.getPrefix());
        pageVO.setPath(data == null ? null : data.getPath());
        pageVO.setTruncated(result.isTruncated());
        pageVO.setNextContinuationToken(result.getNextContinuationToken());
        pageVO.setCommonPrefixes(result.getCommonPrefixes());
        List<CloudStorageObjectNodeVO> items = new ArrayList<CloudStorageObjectNodeVO>();
        for (ObjectInfo item : result.getItems()) {
            items.add(toNode(item, Boolean.FALSE));
        }
        for (String commonPrefix : result.getCommonPrefixes()) {
            items.add(toDirectoryNode(commonPrefix));
        }
        pageVO.setItems(items);
        return pageVO;
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public CloudStorageObjectNodeVO stat(String instanceId, String objectKey) {
        StorageProperties.StorageProvider providerConfig = providerConfig(instanceId);
        ObjectInfo objectInfo = cloudStorageManagerService.stat(providerConfig,
                DownloadObjectRequest.builder().objectKey(objectKey).build());
        return toNode(objectInfo, Boolean.FALSE);
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public CloudStorageUploadVO upload(String instanceId, String targetPath, MultipartFile file) {
        UploadPolicy.check(file);
        StorageProperties.StorageProvider providerConfig = providerConfig(instanceId);
        String objectKey = buildTargetObjectKey(targetPath, file.getOriginalFilename());
        try {
            UploadObjectRequest request = UploadObjectRequest.builder()
                    .objectKey(objectKey)
                    .content(UploadContent.of(file.getInputStream(), file.getSize()))
                    .contentType(file.getContentType())
                    .build();
            UploadResult result = cloudStorageManagerService.upload(providerConfig, request);
            CloudStorageUploadVO uploadVO = new CloudStorageUploadVO();
            uploadVO.setProviderName(result.getProviderName());
            uploadVO.setBucketName(result.getBucketName());
            uploadVO.setObjectKey(result.getObjectKey());
            uploadVO.setSize(result.getSize());
            uploadVO.setUrl(result.getUrl());
            return uploadVO;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to upload file", ex);
        }
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void createDirectory(String instanceId, String path) {
        cloudStorageManagerService.createDirectory(providerConfig(instanceId), path);
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void deleteObject(String instanceId, String objectKey) {
        cloudStorageManagerService.deleteObject(providerConfig(instanceId),
                DeleteObjectRequest.builder().objectKey(objectKey).build());
    }

    @Override
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.READ, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void deleteDirectory(String instanceId, String path) {
        cloudStorageManagerService.deleteDirectory(providerConfig(instanceId), path);
    }

    private StorageProperties.StorageProvider providerConfig(String instanceId) {
        CloudStorageInstanceVO instanceVO = requireEnabledInstance(instanceId);
        return cloudStorageInstanceSupport.toProviderConfig(toInstanceDO(instanceVO));
    }

    /**
     * 要求目标实例存在且启用。
     *
     * @param instanceId 实例标识
     * @return 已启用的实例
     * @throws IllegalArgumentException 输入不满足操作要求
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private CloudStorageInstanceVO requireEnabledInstance(String instanceId) {
        CloudStorageInstanceVO instanceVO = cloudStorageInstanceDao.selectOwned(AuditContext.requireOrgId(), instanceId);
        if (instanceVO == null || !AuditContext.requireOrgId().equals(instanceVO.getOrgId())) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        if (!Integer.valueOf(1).equals(instanceVO.getEnabled())) {
            throw new IllegalStateException("cloud storage instance is disabled");
        }
        return instanceVO;
    }

    /**
     * 将存储对象转换为浏览节点。
     *
     * @param item 当前条目
     * @param directory 目录路径
     * @return 对象节点
     */
    private CloudStorageObjectNodeVO toNode(ObjectInfo item, Boolean directory) {
        CloudStorageObjectNodeVO nodeVO = new CloudStorageObjectNodeVO();
        nodeVO.setDirectory(directory);
        nodeVO.setObjectKey(item.getObjectKey());
        nodeVO.setPath(item.getObjectKey());
        nodeVO.setName(extractName(item.getObjectKey()));
        nodeVO.setSize(item.getSize());
        nodeVO.setEtag(item.getEtag());
        nodeVO.setContentType(item.getContentType());
        nodeVO.setLastModified(item.getLastModified() == null ? null
                : DateUtil.formatDate(LocalDate.from(item.getLastModified().atZone(ZoneId.systemDefault()).toLocalDateTime())));
        return nodeVO;
    }

    /**
     * 构造目录展示节点。
     *
     * @param commonPrefix 共有前缀
     * @return 目录节点
     */
    private CloudStorageObjectNodeVO toDirectoryNode(String commonPrefix) {
        CloudStorageObjectNodeVO nodeVO = new CloudStorageObjectNodeVO();
        nodeVO.setDirectory(Boolean.TRUE);
        nodeVO.setPath(commonPrefix);
        nodeVO.setObjectKey(commonPrefix);
        nodeVO.setName(extractName(commonPrefix));
        nodeVO.setSize(0L);
        return nodeVO;
    }

    /**
     * 根据当前目录生成上传对象键。
     *
     * @param targetPath 目标路径
     * @param originalFilename 原始文件名
     * @return 上传目标键
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private String buildTargetObjectKey(String targetPath, String originalFilename) {
        if (StringUtil.isBlank(originalFilename)) {
            throw new IllegalArgumentException("original file name is empty");
        }
        if (StringUtil.isBlank(targetPath)) {
            return originalFilename;
        }
        return targetPath + "/" + originalFilename;
    }

    /**
     * 从对象路径提取展示名称。
     *
     * @param path 路径
     * @return 路径末级名称
     */
    private String extractName(String path) {
        if (StringUtil.isBlank(path)) {
            return path;
        }
        int index = path.lastIndexOf('/');
        return index < 0 ? path : path.substring(index + 1);
    }

    /**
     * 把实例视图还原为持久化对象，仅复制存储配置字段供底层模板使用。
     *
     * @param instanceVO 实例视图
     * @return 实例持久化对象
     */
    private CloudStorageInstanceDO toInstanceDO(CloudStorageInstanceVO instanceVO) {
        CloudStorageInstanceDO instanceDO = new CloudStorageInstanceDO();
        instanceDO.setInstanceId(instanceVO.getInstanceId());
        instanceDO.setInstanceName(instanceVO.getInstanceName());
        instanceDO.setStoreType(instanceVO.getStoreType());
        instanceDO.setEndpoint(instanceVO.getEndpoint());
        instanceDO.setRegion(instanceVO.getRegion());
        instanceDO.setBucketName(instanceVO.getBucketName());
        instanceDO.setPrefix(instanceVO.getPrefix());
        instanceDO.setAccessKey(instanceVO.getAccessKey());
        instanceDO.setSecretKey(instanceVO.getSecretKey());
        instanceDO.setRootPath(instanceVO.getRootPath());
        instanceDO.setDomain(instanceVO.getDomain());
        instanceDO.setPathStyleAccess(instanceVO.getPathStyleAccess());
        instanceDO.setPublicRead(instanceVO.getPublicRead());
        instanceDO.setExtraJson(instanceVO.getExtraJson());
        instanceDO.setEnabled(instanceVO.getEnabled());
        instanceDO.setRemark(instanceVO.getRemark());
        return instanceDO;
    }
}
