package com.peach.setting.openfeign;

import com.peach.common.constant.ServiceNameConstant;
import com.peach.common.response.Response;
import com.peach.setting.dto.TenantProvisioningDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * 受信租户初始化服务契约，无成功降级。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@FeignClient(contextId = "tenantSettingProvisioning", name = ServiceNameConstant.SETTING_SERVICE,
        path = "/setting/internal/tenant")
public interface TenantProvisioningFeignClient {
    /** 按稳定业务键初始化必要配置，超时后可安全重试。 */
    @PostMapping("/initialize")
    Response initialize(@RequestHeader("X-Peach-Service-Action") String action,
                        @RequestHeader("X-Peach-Target-Tenant") String tenantId,
                        @RequestBody TenantProvisioningDTO input);

    /** 重新检查已持久化必要配置。 */
    @PostMapping("/check")
    Response check(@RequestHeader("X-Peach-Service-Action") String action,
                   @RequestHeader("X-Peach-Target-Tenant") String tenantId,
                   @RequestBody TenantProvisioningDTO input);
}
