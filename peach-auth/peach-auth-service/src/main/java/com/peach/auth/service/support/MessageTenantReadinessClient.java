package com.peach.auth.service.support;

import com.peach.common.response.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 消息模块的限定租户检查客户端。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@FeignClient(name = "peach-message", contextId = "tenantMessageReadiness")
public interface MessageTenantReadinessClient {

    @PostMapping("/message/internal/tenant/check")
    Response check(@RequestHeader("X-Peach-Service-Action") String action,
                   @RequestHeader("X-Peach-Target-Tenant") String target,
                   @RequestParam("tenantId") String tenantId);
}
