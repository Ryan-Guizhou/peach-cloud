package com.peach.auth.service.support;

import com.peach.common.response.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 文件模块受众明确的初始化检查客户端，失败不降级为成功。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@FeignClient(name = "peach-fileservice", contextId = "tenantFileReadiness")
public interface FileTenantReadinessClient {

    /**
     * 使用绑定用途和目标租户的服务身份调用文件服务，核验租户模块配置是否就绪。
     * @param action 签名绑定的内部服务用途
     * @param target 签名绑定的目标租户ID
     * @param tenantId 目标租户业务ID
     * @return 远端服务返回的租户模块就绪校验结果
     */
    @PostMapping("/file/internal/tenant/check")
    Response check(@RequestHeader("X-Peach-Service-Action") String action,
                   @RequestHeader("X-Peach-Target-Tenant") String target,
                   @RequestParam("tenantId") String tenantId);
}
