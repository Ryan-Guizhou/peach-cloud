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
    /**
     * 按稳定业务键初始化必要配置，超时后可安全重试。
     * @param action 签名绑定的内部服务用途
     * @param tenantId 目标真实租户业务ID
     * @param input 租户必要配置初始化请求
     * @return 幂等初始化结果，供调用方校验成功状态
     */
    @PostMapping("/initialize")
    Response initialize(@RequestHeader("X-Peach-Service-Action") String action,
                        @RequestHeader("X-Peach-Target-Tenant") String tenantId,
                        @RequestBody TenantProvisioningDTO input);

    /**
     * 重新检查已持久化必要配置。
     * @param action 签名绑定的内部服务用途
     * @param tenantId 目标真实租户业务ID
     * @param input 租户必要配置初始化请求
     * @return 必要配置是否已就绪的远端响应
     */
    @PostMapping("/check")
    Response check(@RequestHeader("X-Peach-Service-Action") String action,
                   @RequestHeader("X-Peach-Target-Tenant") String tenantId,
                   @RequestBody TenantProvisioningDTO input);
}
