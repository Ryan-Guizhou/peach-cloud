package com.peach.auth.rest.internal;

import com.peach.auth.dto.TenantOrganizationModeDTO;
import com.peach.auth.dto.TenantProfileDTO;
import com.peach.auth.service.impl.OrganizationLifecycleService;
import com.peach.auth.service.impl.TenantProfileService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前企业资料及组织模式入口，与平台租户治理明确分离。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Indexed
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/tenant/profile")
public class TenantProfileController {
    private final TenantProfileService profileService;
    private final OrganizationLifecycleService lifecycleService;

    @Operation(summary = "读取当前企业资料")
    @GetMapping("/get")
    public Response get() {
        return Response.success(profileService.get());
    }

    @Operation(summary = "维护当前企业基本资料")
    @PostMapping("/update")
    public Response update(@Validated @RequestBody TenantProfileDTO input) {
        profileService.update(input);
        return Response.success();
    }

    @Operation(summary = "迁移当前企业的组织模式")
    @PostMapping("/organizationMode")
    public Response changeMode(@Validated @RequestBody TenantOrganizationModeDTO input) {
        lifecycleService.changeMode(input);
        return Response.success();
    }
}
