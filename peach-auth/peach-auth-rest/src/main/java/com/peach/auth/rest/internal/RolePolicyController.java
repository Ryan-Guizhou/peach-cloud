package com.peach.auth.rest.internal;

import com.peach.auth.dto.RolePolicyCommandDTO;
import com.peach.auth.dto.PrivilegedGrantDTO;
import com.peach.auth.service.impl.RolePolicyService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 五区工作区的数据、字段与作用域入口，初次敏感任命限定平台受保护流程。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "RolePolicyController", description = "角色数据与字段授权")
public class RolePolicyController {
    private final RolePolicyService service;

    @GetMapping("/auth/role/policies")
    @Operation(summary = "查询角色作用域、数据和字段策略")
    public Response policies(@NotBlank String roleId) {
        return Response.success(service.workspace(roleId));
    }

    @PostMapping("/auth/role/savePolicies")
    @Operation(summary = "原子保存角色数据和字段策略")
    public Response savePolicies(@Validated @RequestBody RolePolicyCommandDTO input) {
        service.savePolicies(input);
        return Response.success();
    }

    @PostMapping("/auth/role/saveAssignments")
    @Operation(summary = "原子保存成员角色作用域")
    public Response saveAssignments(@Validated @RequestBody RolePolicyCommandDTO input) {
        service.saveAssignments(input);
        return Response.success();
    }

    @PostMapping("/auth/platform/field/appoint")
    @Operation(summary = "按租户确认名单初次任命敏感字段管理者")
    public Response appointFields(@Validated @RequestBody RolePolicyCommandDTO input) {
        service.appointFields(input);
        return Response.success();
    }

    @GetMapping("/auth/platform/field/workspace")
    @Operation(summary = "读取敏感任命的目标角色授权配置")
    public Response appointmentWorkspace(@NotBlank String roleId) {
        return Response.success(service.appointmentWorkspace(roleId));
    }

    @PostMapping("/auth/platform/capability/appoint")
    @Operation(summary = "按确认名单限时任命敏感操作")
    public Response appointCapabilities(@Validated @RequestBody PrivilegedGrantDTO input) {
        service.appointCapabilities(input);
        return Response.success();
    }
}
