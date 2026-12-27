package com.peach.fileservice.service.impl;

import lombok.RequiredArgsConstructor;
import com.peach.enums.StorageType;

import com.peach.common.unique.UniqueIdFacade;
import java.util.Objects;
import com.peach.common.util.StringUtil;
import com.peach.fileservice.dao.CloudStorageInstanceDao;
import com.peach.fileservice.dto.CloudStorageInstanceSaveDTO;
import com.peach.fileservice.entity.CloudStorageInstanceDO;
import com.peach.fileservice.qo.CloudStorageInstanceQO;
import com.peach.fileservice.service.ICloudStorageInstanceService;
import com.peach.fileservice.service.support.StorageInstanceCache;
import com.peach.fileservice.vo.CloudStorageInstanceVO;
import com.peach.manager.CloudStorageManagerService;
import com.peach.common.audit.AuditContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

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
public class CloudStorageInstanceServiceImpl implements ICloudStorageInstanceService {

    private static final Integer ENABLED = 1;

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
        instanceDO.fillCreateTime();
        cloudStorageInstanceDao.insert(instanceDO);
        StorageInstanceCache.evictAfterCommit(storageInstanceCache, requireOrgId(), instanceDO.getInstanceId());
        return selectById(instanceDO.getInstanceId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public CloudStorageInstanceVO update(CloudStorageInstanceSaveDTO data) {
        validateSaveRequest(data, true);
        CloudStorageInstanceVO stored = cloudStorageInstanceDao.selectById(data.getInstanceId());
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
        cloudStorageInstanceDao.updateById(instanceDO);
        StorageInstanceCache.evictAfterCommit(storageInstanceCache, requireOrgId(), data.getInstanceId());
        return selectById(data.getInstanceId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delete(String instanceId) {
        requireById(instanceId);
        cloudStorageInstanceDao.delById(instanceId);
        StorageInstanceCache.evictAfterCommit(storageInstanceCache, requireOrgId(), instanceId);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void enable(String instanceId) {
        updateStatus(instanceId, ENABLED);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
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
        return storageInstanceCache.readEnabled(requireOrgId(),
                () -> sanitize(cloudStorageInstanceDao.selectByQO(query)));
    }

    private void updateStatus(String instanceId, Integer status) {
        requireById(instanceId);
        CloudStorageInstanceDO update = new CloudStorageInstanceDO();
        update.setInstanceId(instanceId);
        update.setEnabled(status);
        update.fillModifyTime(cloudStorageInstanceSupport.currentOperator());
        cloudStorageInstanceDao.updateById(update);
        StorageInstanceCache.evictAfterCommit(storageInstanceCache, requireOrgId(), instanceId);
    }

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
        instanceDO.setExtraJson(data.getExtraJson());
        instanceDO.setEnabled(data.getEnabled() == null ? ENABLED : data.getEnabled());
        instanceDO.setRemark(data.getRemark());
        if (instanceDO.getSecretKey() != null && instanceDO.getSecretKey().length() > 512) {
            throw new IllegalArgumentException("validation.field.length");
        }
        return instanceDO;
    }

    private CloudStorageInstanceVO requireById(String instanceId) {
        String orgId = requireOrgId();
        CloudStorageInstanceVO instanceVO = storageInstanceCache.read(orgId, instanceId, () -> {
            CloudStorageInstanceVO loaded = cloudStorageInstanceDao.selectById(instanceId);
            return loaded == null ? null : sanitize(loaded);
        });
        if (instanceVO == null || !orgId.equals(instanceVO.getOrgId())) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        return instanceVO;
    }

    private CloudStorageInstanceVO sanitize(CloudStorageInstanceVO instance) {
        instance.setSecretKeyMasked(StringUtil.isBlank(instance.getSecretKey()) ? null : "******");
        instance.setSecretKey(null);
        instance.setAccessKey(null);
        return instance;
    }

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
