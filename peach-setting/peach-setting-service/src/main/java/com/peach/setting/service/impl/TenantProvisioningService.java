package com.peach.setting.service.impl;

import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.internal.TrustedServiceContext;
import com.peach.setting.dao.DictTypeDao;
import com.peach.setting.dto.TenantProvisioningDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 按租户稳定种子键初始化基础配置，不覆盖已有数据或恢复停用配置。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Indexed
@Service
@RequiredArgsConstructor
public class TenantProvisioningService {
    private final DictTypeDao dictTypeDao;

    /** 远程超时后重复调用只核验既有业务键，不重置用户设置。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void initialize(TenantProvisioningDTO input) {
        TrustedServiceContext.requireAction("tenant.initialize", input.getTenantId());
        requireCommand(input);
        ThrowUtil.throwIf(!"PENDING".equals(dictTypeDao.provisioningTenantStatus(input.getTenantId())),
                () -> new BusinessException("Tenant is not awaiting initialization"));
        String now = DateUtil.nowTime();
        dictTypeDao.seedTenantDictionary(input.getTenantId(), now);
        dictTypeDao.seedTenantDictionaryItems(input.getTenantId(), now);
        dictTypeDao.seedTenantLanguage(input.getTenantId(), now);
        requireReady(input.getTenantId());
    }

    /** 复核必要配置，删除或停用导致检查失败，不能伪装开通成功。 */
    public void check(TenantProvisioningDTO input) {
        TrustedServiceContext.requireAction("tenant.check", input.getTenantId());
        requireCommand(input);
        String state = dictTypeDao.provisioningTenantStatus(input.getTenantId());
        ThrowUtil.throwIf(!"PENDING".equals(state) && !"ACTIVE".equals(state),
                () -> new BusinessException("Tenant is unavailable"));
        requireReady(input.getTenantId());
    }

    private void requireCommand(TenantProvisioningDTO input) {
        ThrowUtil.throwIf(!("TENANT:" + input.getTenantId() + ":SETTING:v1").equals(input.getInitKey()),
                () -> new BusinessException("Tenant initialization idempotency key is invalid"));
    }

    private void requireReady(String tenantId) {
        ThrowUtil.throwIf(dictTypeDao.countTenantProvisioning(tenantId) != 2,
                () -> new BusinessException("Required tenant settings are unavailable"));
    }
}
