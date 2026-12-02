package com.peach.auth.service.impl;

import com.peach.auth.service.support.TenantModuleReadiness;
import com.peach.common.exception.BusinessException;
import com.peach.common.response.Response;
import com.peach.common.util.ThrowUtil;
import com.peach.setting.dto.TenantProvisioningDTO;
import com.peach.setting.openfeign.TenantProvisioningFeignClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import java.util.Set;

/**
 * 配置服务的幂等初始化与重新核验，网络错误交由持久任务退避重试。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class TenantSettingInitializationService implements TenantModuleReadiness {
    private final TenantProvisioningFeignClient provisioningClient;

    /** 初始化必需租户配置，未知响应和降级失败均不能完成任务。 */
    public void initialize(String tenantId) {
        Response response = provisioningClient.initialize("tenant.initialize", tenantId, command(tenantId));
        ThrowUtil.throwIf(response == null || !response.isSuccess(),
                () -> new BusinessException("Tenant setting initialization is unavailable"));
    }

    @Override
    public Set<String> modules() {
        return Set.of("setting");
    }

    @Override
    public void check(String tenantId) {
        Response response = provisioningClient.check("tenant.check", tenantId, command(tenantId));
        ThrowUtil.throwIf(response == null || !response.isSuccess(),
                () -> new BusinessException("Tenant settings are not ready"));
    }

    /**
     * 为真实租户构造稳定的 SETTING 初始化命令，重试沿用同一业务键。
     * @param tenantId 目标租户业务ID
     * @return 远端设置初始化命令
     */
    private TenantProvisioningDTO command(String tenantId) {
        TenantProvisioningDTO input = new TenantProvisioningDTO();
        input.setTenantId(tenantId);
        input.setInitKey("TENANT:" + tenantId + ":SETTING:v1");
        return input;
    }
}
