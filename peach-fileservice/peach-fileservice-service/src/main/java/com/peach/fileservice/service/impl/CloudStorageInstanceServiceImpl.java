package com.peach.fileservice.service.impl;

import lombok.RequiredArgsConstructor;

import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.common.util.StringUtil;
import com.peach.fileservice.dao.CloudStorageInstanceDao;
import com.peach.fileservice.dto.CloudStorageInstanceSaveDTO;
import com.peach.fileservice.entity.CloudStorageInstanceDO;
import com.peach.fileservice.qo.CloudStorageInstanceQO;
import com.peach.fileservice.service.ICloudStorageInstanceService;
import com.peach.fileservice.vo.CloudStorageInstanceVO;
import com.peach.manager.CloudStorageManagerService;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.data.AuthorizationWriteGuard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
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
@Indexed
@Service
@RequiredArgsConstructor
public class CloudStorageInstanceServiceImpl implements ICloudStorageInstanceService {

    private static final Integer ENABLED = 1;

    private static final Integer DISABLED = 0;

    private final AuthorizationWriteGuard writeGuard;

    private final CloudStorageInstanceDao cloudStorageInstanceDao;

    private final CloudStorageInstanceSupport cloudStorageInstanceSupport;

    private final CloudStorageManagerService cloudStorageManagerService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CloudStorageInstanceVO add(CloudStorageInstanceSaveDTO data) {
        validateSaveRequest(data, false);
        CloudStorageInstanceDO instanceDO = buildForSave(data, null);
        instanceDO.setInstanceId(UniqueIdFacade.nextId());
        writeGuard.requireCurrent();
        var actor = SecurityContextHolder.get();
        instanceDO.setAuthDomain(actor.getAuthDomain());
        instanceDO.setDomainKey("PLATFORM".equals(actor.getAuthDomain()) ? "PLATFORM" : "TENANT:" + actor.getTenantId());
        instanceDO.setScopeRef("DOMAIN");
        instanceDO.setIsDelete(0);
        instanceDO.setTenantId(actor.getTenantId());
        instanceDO.setOrgId(null);
        instanceDO.fillCreateTime(actor.getUserId());
        cloudStorageInstanceDao.insert(instanceDO);
        return selectById(instanceDO.getInstanceId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CloudStorageInstanceVO update(CloudStorageInstanceSaveDTO data) {
        writeGuard.requireCurrent();
        validateSaveRequest(data, true);
        CloudStorageInstanceVO stored = cloudStorageInstanceDao.selectById(data.getInstanceId());
        if (stored == null) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        CloudStorageInstanceDO instanceDO = buildForSave(data, stored);
        instanceDO.setInstanceId(data.getInstanceId());
        instanceDO.fillModifyTime(cloudStorageInstanceSupport.currentOperator());
        cloudStorageInstanceDao.updateById(instanceDO);
        return selectById(data.getInstanceId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String instanceId) {
        writeGuard.requireCurrent();
        requireById(instanceId);
        cloudStorageInstanceDao.delById(instanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(String instanceId) {
        updateStatus(instanceId, ENABLED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(String instanceId) {
        updateStatus(instanceId, DISABLED);
    }

    @Override
    public boolean testConnection(CloudStorageInstanceSaveDTO data) {
        validateSaveRequest(data, false);
        CloudStorageInstanceVO stored = StringUtil.isBlank(data.getInstanceId()) ? null
                : cloudStorageInstanceDao.selectById(data.getInstanceId());
        if (StringUtil.isNotBlank(data.getInstanceId()) && stored == null) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        CloudStorageInstanceDO instanceDO = buildForSave(data, stored);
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
        fillCurrentTenantOrg(data);
        CloudStorageInstanceDO query = new CloudStorageInstanceDO();
        query.setInstanceName(data.getInstanceName());
        query.setStoreType(data.getStoreType());
        query.setEnabled(data.getEnabled());
        query.setTenantId(data.getTenantId());
        query.setOrgId(data.getOrgId());
        List<CloudStorageInstanceVO> records = cloudStorageInstanceDao.select(query);
        return sanitize(records);
    }

    @Override
    public List<CloudStorageInstanceVO> listEnabled() {
        List<CloudStorageInstanceVO> records = cloudStorageInstanceDao.selectAllEnabled();
        return sanitize(records);
    }

    private void updateStatus(String instanceId, Integer status) {
        writeGuard.requireCurrent();
        requireById(instanceId);
        CloudStorageInstanceDO update = new CloudStorageInstanceDO();
        update.setInstanceId(instanceId);
        update.setEnabled(status);
        update.fillModifyTime(cloudStorageInstanceSupport.currentOperator());
        cloudStorageInstanceDao.updateById(update);
    }

    private CloudStorageInstanceDO buildForSave(CloudStorageInstanceSaveDTO data, CloudStorageInstanceVO stored) {
        CloudStorageInstanceDO instanceDO = new CloudStorageInstanceDO();
        instanceDO.setInstanceName(data.getInstanceName());
        instanceDO.setStoreType(data.getStoreType());
        instanceDO.setEndpoint(data.getEndpoint());
        instanceDO.setRegion(data.getRegion());
        instanceDO.setBucketName(data.getBucketName());
        instanceDO.setPrefix(data.getPrefix());
        instanceDO.setAccessKey(StringUtil.isNotBlank(data.getAccessKey()) ? data.getAccessKey()
                : stored == null ? null : stored.getAccessKey());
        if (StringUtil.isNotBlank(data.getSecretKey())) {
            instanceDO.setSecretKey(cloudStorageInstanceSupport.encryptSecret(data.getSecretKey()));
        } else if (stored != null) {
            instanceDO.setSecretKey(stored.getSecretKey());
        }
        instanceDO.setRootPath(data.getRootPath());
        instanceDO.setDomain(data.getDomain());
        instanceDO.setPathStyleAccess(data.getPathStyleAccess() == null ? 0 : data.getPathStyleAccess());
        instanceDO.setPublicRead(data.getPublicRead() == null ? 0 : data.getPublicRead());
        instanceDO.setExtraJson(data.getExtraJson() != null ? cloudStorageInstanceSupport.encryptExtra(data.getExtraJson())
                : stored == null ? null : stored.getExtraJson());
        instanceDO.setEnabled(data.getEnabled() == null ? ENABLED : data.getEnabled());
        instanceDO.setRemark(data.getRemark());
        return instanceDO;
    }

    private CloudStorageInstanceVO requireById(String instanceId) {
        CloudStorageInstanceVO instanceVO = cloudStorageInstanceDao.selectById(instanceId);
        if (instanceVO == null) {
            throw new IllegalArgumentException("cloud storage instance not found");
        }
        instanceVO.setSecretKeyMasked(DesensitizeUtil.maskSecret(instanceVO.getSecretKey()));
        instanceVO.setSecretKey(null);
        instanceVO.setAccessKey(null);
        instanceVO.setExtraJson(null);
        return instanceVO;
    }

    private void validateSaveRequest(CloudStorageInstanceSaveDTO data, boolean update) {
        if (data == null) {
            throw new IllegalArgumentException("request data is empty");
        }
        if (update && StringUtil.isBlank(data.getInstanceId())) {
            throw new IllegalArgumentException("instanceId is empty");
        }
    }

    private List<CloudStorageInstanceVO> sanitize(List<CloudStorageInstanceVO> records) {
        List<CloudStorageInstanceVO> result = new ArrayList<CloudStorageInstanceVO>();
        for (CloudStorageInstanceVO instanceVo : records) {
            if (instanceVo == null) {
                continue;
            }
            instanceVo.setSecretKeyMasked(DesensitizeUtil.maskSecret(instanceVo.getSecretKey()));
            instanceVo.setSecretKey(null);
            instanceVo.setAccessKey(null);
            instanceVo.setExtraJson(null);
            result.add(instanceVo);
        }
        return result;
    }

    private void fillCurrentTenantOrg(CloudStorageInstanceQO qo) {
        qo.setTenantId(requireTenantId());
        qo.setOrgId(requireOrgId());
    }

    private String requireTenantId() {
        return SecurityContextHolder.get().getTenantId();
    }

    private String requireOrgId() {
        return SecurityContextHolder.get().getOrgId();
    }
}
