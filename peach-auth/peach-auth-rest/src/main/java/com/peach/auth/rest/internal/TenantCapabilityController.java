package com.peach.auth.rest.internal;

import com.peach.auth.dto.TenantCapabilityDTO;
import com.peach.auth.dto.SensitiveCapabilityDTO;
import com.peach.auth.qo.TenantCapabilityQO;
import com.peach.auth.service.impl.TenantCapabilityService;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台租户能力开通管理，限定全局定义与真实租户。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/platform/tenant/capability")
@Tag(name = "TenantCapabilityController", description = "租户能力开通管理")
public class TenantCapabilityController {

    private final TenantCapabilityService capabilityService;

    @PostMapping("/pageList")
    @Operation(summary = "分页查询租户能力目录")
    public Response pageList(@Validated @RequestBody TenantCapabilityQO query) {
        return Response.success(capabilityService.pageList(query));
    }

    @PostMapping("/status")
    @Operation(summary = "变更待激活租户的能力状态")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'变更租户能力,租户ID:['+#p0.tenantId+'],定义ID:['+#p0.definitionId+']'")
    public Response status(@Validated @RequestBody TenantCapabilityDTO input) {
        capabilityService.changeState(input);
        return Response.success();
    }
    @PostMapping("/sensitive")
    @Operation(summary = "Explicit protected sensitive capability appointment")
    public Response sensitive(@Validated @RequestBody SensitiveCapabilityDTO input) {
        capabilityService.changeSensitiveState(input);
        return Response.success();
    }
}
