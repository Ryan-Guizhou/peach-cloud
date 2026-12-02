package com.peach.setting.rest.external;

import com.peach.common.response.Response;
import com.peach.setting.dto.TenantProvisioningDTO;
import com.peach.setting.service.impl.TenantProvisioningService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仅受信服务可调用的租户配置开通接口。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Indexed
@RestController
@RequiredArgsConstructor
@RequestMapping("/setting/internal/tenant")
public class TenantProvisioningController {
    private final TenantProvisioningService provisioningService;

    @Operation(summary = "初始化租户必需配置")
    @PostMapping("/initialize")
    public Response initialize(@Validated @RequestBody TenantProvisioningDTO input) {
        provisioningService.initialize(input);
        return Response.success();
    }

    @Operation(summary = "核验租户配置就绪")
    @PostMapping("/check")
    public Response check(@Validated @RequestBody TenantProvisioningDTO input) {
        provisioningService.check(input);
        return Response.success();
    }
}
