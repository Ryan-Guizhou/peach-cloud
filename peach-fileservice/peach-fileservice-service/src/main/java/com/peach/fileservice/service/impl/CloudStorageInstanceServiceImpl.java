package com.peach.fileservice.service.impl;

import com.peach.common.audit.AuditContext;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.enums.StorageType;
import com.peach.fileservice.common.FileDomainConstant;
import com.peach.fileservice.dao.CloudStorageInstanceDao;
import com.peach.fileservice.dto.CloudStorageInstanceSaveDTO;
import com.peach.fileservice.entity.CloudStorageInstanceDO;
import com.peach.fileservice.qo.CloudStorageInstanceQO;
import com.peach.fileservice.service.ICloudStorageInstanceService;
import com.peach.fileservice.service.support.StorageInstanceCache;
import com.peach.fileservice.vo.CloudStorageInstanceVO;
import com.peach.manager.CloudStorageManagerService;
import com.peach.redission.distrbutedlock.annoation.DistrbutedLock;
import com.peach.redission.distrbutedlock.locker.LockType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 云存储实例服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class CloudStorageInstanceServiceImpl implements ICloudStorageInstanceService {

    /**
     * 可用于文件操作的实例状态。
     */
    private static final Integer ENABLED = 1;

    /**
     * 已停用的实例状态。
     */
    private static final Integer DISABLED = 0;

    private final CloudStorageInstanceDao cloudStorageInstanceDao;

    private final CloudStorageInstanceSupport cloudStorageInstanceSupport;

    private final CloudStorageManagerService cloudStorageManagerService;

    private final StorageInstanceCache storageInstanceCache;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public CloudStorageInstanceVO add(CloudStorageInstanceSaveDTO data) {
        validateSaveRequest(data, false);
        CloudStorageInstanceDO instanceDO = buildForSave(data, null);
        instanceDO.setInstanceId(UniqueIdFacade.nextId());
        instanceDO.setBuiltIn(0);
        instanceDO.setOrgId(requireOrgId());
        instanceDO.fillCreateTime();
        cloudStorageInstanceDao.insert(instanceDO);
        cloudStorageInstanceDao.advanceCatalog(requireOrgId());
        return selectById(instanceDO.getInstanceId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "storage-instance", keys = "#p0?.instanceId", scoped = true,
            lockType = LockType.WRITE, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public CloudStorageInstanceVO update(CloudStorageInstanceSaveDTO data) {
        validateSaveRequest(data, true);
        CloudStorageInstanceVO stored = cloudStorageInstanceDao.selectOwned(requireOrgId(), data.getInstanceId());
        if (stored == null || !requireOrgId().equals(stored.getOrgId())) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        if (StorageType.parse(stored.getStoreType()) != StorageType.parse(data.getStoreType())) {
            throw new IllegalArgumentException("validation.storage.type");
        }
        if (StringUtil.isNotBlank(stored.getSecretKey()) && StringUtil.isBlank(data.getSecretKey())
                && (!Objects.equals(stored.getEndpoint(), data.getEndpoint())
                || (StringUtil.isNotBlank(data.getAccessKey()) && !Objects.equals(stored.getAccessKey(), data.getAccessKey())))) {
            throw new IllegalArgumentException("validation.storage.credentials");
        }
        CloudStorageInstanceDO instanceDO = buildForSave(data, stored);
        instanceDO.setInstanceId(data.getInstanceId());
        instanceDO.fillModifyTime(cloudStorageInstanceSupport.currentOperator());
        instanceDO.setOrgId(requireOrgId());
        if (cloudStorageInstanceDao.updateOwned(instanceDO) != 1) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        cloudStorageInstanceDao.advanceCatalog(requireOrgId());
        return selectById(data.getInstanceId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.WRITE, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void delete(String instanceId) {
        String orgId = requireOrgId();
        String locked = cloudStorageInstanceDao.lockOwned(orgId, instanceId);
        if (StringUtil.isBlank(locked)) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        CloudStorageInstanceDO target = new CloudStorageInstanceDO();
        target.setOrgId(orgId);
        target.setInstanceId(locked);
        cloudStorageInstanceDao.del(target);
        if (cloudStorageInstanceDao.selectOwned(orgId, locked) != null) {
            throw new IllegalStateException("Storage instance deletion failed");
        }
        cloudStorageInstanceDao.advanceCatalog(requireOrgId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.WRITE, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void enable(String instanceId) {
        updateStatus(instanceId, ENABLED);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @DistrbutedLock(name = "storage-instance", keys = "#p0", scoped = true,
            lockType = LockType.WRITE, waitTime = FileDomainConstant.LOCK_WAIT_SECONDS)
    public void disable(String instanceId) {
        updateStatus(instanceId, DISABLED);
    }

    @Override
    public boolean testConnection(CloudStorageInstanceSaveDTO data) {
        validateSaveRequest(data, false);
        CloudStorageInstanceDO instanceDO = buildForSave(data, null);
        return cloudStorageManagerService.testConnection(cloudStorageInstanceSupport.toProviderConfig(instanceDO));
    }

    @Override
    public CloudStorageInstanceVO selectById(String instanceId) {
        return requireById(instanceId);
    }


    @Override
    public List<CloudStorageInstanceVO> list(CloudStorageInstanceQO data) {
        if (data == null) {
            data = new CloudStorageInstanceQO();
        }
        fillCurrentOrg(data);
        return sanitize(cloudStorageInstanceDao.selectByQO(data));
    }

    @Override
    public List<CloudStorageInstanceVO> listEnabled() {
        CloudStorageInstanceQO query = new CloudStorageInstanceQO();
        query.setEnabled(ENABLED);
        fillCurrentOrg(query);
        return storageInstanceCache.readEnabled(query.getOrgId(), cloudStorageInstanceDao.catalogVersion(query.getOrgId()),
                () -> sanitize(cloudStorageInstanceDao.selectByQO(query))).stream()
                .map(StorageInstanceCache::copy).toList();
    }

    /**
     * 更新存储实例启用状态。
     *
     * @param instanceId 实例标识
     * @param status 当前状态
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void updateStatus(String instanceId, Integer status) {
        requireById(instanceId);
        CloudStorageInstanceDO update = new CloudStorageInstanceDO();
        update.setInstanceId(instanceId);
        update.setEnabled(status);
        update.fillModifyTime(cloudStorageInstanceSupport.currentOperator());
        update.setOrgId(requireOrgId());
        if (cloudStorageInstanceDao.updateOwned(update) != 1) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        cloudStorageInstanceDao.advanceCatalog(requireOrgId());
    }

    /**
     * 将提交参数合并为待保存的实例。
     *
     * @param data 业务数据
     * @param stored 已保存记录
     * @return 待保存的实例
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private CloudStorageInstanceDO buildForSave(CloudStorageInstanceSaveDTO data, CloudStorageInstanceVO stored) {
        CloudStorageInstanceDO instanceDO = new CloudStorageInstanceDO();
        instanceDO.setInstanceName(data.getInstanceName());
        instanceDO.setStoreType(data.getStoreType());
        instanceDO.setEndpoint(data.getEndpoint());
        instanceDO.setRegion(data.getRegion());
        instanceDO.setBucketName(data.getBucketName());
        instanceDO.setPrefix(data.getPrefix());
        instanceDO.setAccessKey(StringUtil.isBlank(data.getAccessKey()) && stored != null
                ? stored.getAccessKey() : data.getAccessKey());
        if (StringUtil.isNotBlank(data.getSecretKey())) {
            instanceDO.setSecretKey(cloudStorageInstanceSupport.encryptSecret(data.getSecretKey()));
        } else if (stored != null) {
            instanceDO.setSecretKey(stored.getSecretKey());
        }
        instanceDO.setRootPath(data.getRootPath());
        instanceDO.setDomain(data.getDomain());
        instanceDO.setPathStyleAccess(data.getPathStyleAccess() == null ? 0 : data.getPathStyleAccess());
        instanceDO.setPublicRead(data.getPublicRead() == null ? 0 : data.getPublicRead());
        instanceDO.setExtraJson(StringUtil.isBlank(data.getExtraJson()) ? null : data.getExtraJson());
        instanceDO.setEnabled(data.getEnabled() == null ? ENABLED : data.getEnabled());
        instanceDO.setRemark(data.getRemark());
        if (instanceDO.getSecretKey() != null && instanceDO.getSecretKey().length() > 512) {
            throw new IllegalArgumentException(ValidationMessageKey.FIELD_LENGTH);
        }
        return instanceDO;
    }

    /**
     * 查询实例并拒绝未知标识。
     *
     * @param instanceId 实例标识
     * @return 目标实例
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private CloudStorageInstanceVO requireById(String instanceId) {
        String orgId = requireOrgId();
        CloudStorageInstanceVO instanceVO = storageInstanceCache.read(orgId, instanceId,
                cloudStorageInstanceDao.catalogVersion(orgId), () -> {
                    CloudStorageInstanceVO loaded = cloudStorageInstanceDao.selectOwned(orgId, instanceId);
                    return loaded == null ? null : sanitize(loaded);
                });
        if (instanceVO == null || !orgId.equals(instanceVO.getOrgId())) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        return StorageInstanceCache.copy(instanceVO);
    }

    /**
     * 移除实例信息中的敏感值。
     *
     * @param instance 存储实例
     * @return 脱敏后的实例
     */
    private CloudStorageInstanceVO sanitize(CloudStorageInstanceVO instance) {
        instance.setSecretKeyMasked(StringUtil.isBlank(instance.getSecretKey()) ? null : "******");
        instance.setSecretKey(null);
        instance.setAccessKey(null);
        instance.setExtraJson(null);
        return instance;
    }

    /**
     * 检查实例保存请求的必需字段。
     *
     * @param data 业务数据
     * @param update 更新标记
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void validateSaveRequest(CloudStorageInstanceSaveDTO data, boolean update) {
        if (data == null) {
            throw new IllegalArgumentException("request data is empty");
        }
        if (update && StringUtil.isBlank(data.getInstanceId())) {
            throw new IllegalArgumentException("instanceId is empty");
        }
        cloudStorageInstanceSupport.parseExtra(data.getExtraJson());
        StorageType type;
        try {
            type = StorageType.parse(data.getStoreType());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("validation.storage.type");
        }
        if (type == StorageType.LOCAL || type == StorageType.NAS) {
            cloudStorageInstanceSupport.browserPath(data.getRootPath());
        } else if (type != StorageType.SFTP) {
            if (StringUtil.isBlank(data.getBucketName())
                    || (!update && (StringUtil.isBlank(data.getAccessKey()) || StringUtil.isBlank(data.getSecretKey())))) {
                throw new IllegalArgumentException("validation.storage.credentials");
            }
        }
    }

    /**
     * 清理存储实例对外展示的信息。
     *
     * @param records 记录集合
     * @return 脱敏后的实例列表
     */
    private List<CloudStorageInstanceVO> sanitize(List<CloudStorageInstanceVO> records) {
        List<CloudStorageInstanceVO> result = new ArrayList<CloudStorageInstanceVO>();
        for (CloudStorageInstanceVO instanceVo : records) {
            if (instanceVo == null) {
                continue;
            }
            result.add(sanitize(instanceVo));
        }
        return result;
    }

    private void fillCurrentOrg(CloudStorageInstanceQO qo) {
        qo.setOrgId(requireOrgId());
    }
    private String requireOrgId() {
        return AuditContext.requireOrgId();
    }
}
