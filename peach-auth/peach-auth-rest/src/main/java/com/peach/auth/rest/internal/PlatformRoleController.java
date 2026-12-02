package com.peach.auth.rest.internal;

import com.peach.auth.dto.PlatformRoleDTO;
import com.peach.auth.service.impl.PlatformRoleService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台普通角色显式治理入口，所有操作由持久超管路径保护。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/platform/role")
@Tag(name = "PlatformRoleController", description = "平台普通角色治理")
public class PlatformRoleController {
    private final PlatformRoleService service;
    @PostMapping("/pageList")
    @Operation(summary = "平台角色分页")
    public Response pageList(@RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "20") int pageSize) {
        return Response.success(service.pageList(pageNum, pageSize));
    }
    @GetMapping("/selectById")
    @Operation(summary = "查询平台角色工作区")
    public Response selectById(String roleId) {
        return Response.success(service.selectById(roleId));
    }
    @PostMapping("/save")
    @Operation(summary = "原子配置平台普通角色及明确治理目标")
    public Response save(@Validated @RequestBody PlatformRoleDTO input) {
        service.save(input);
        return Response.success();
    }
    @DeleteMapping("/delete")
    @Operation(summary = "撤销普通平台角色")
    public Response delete(@NotBlank String roleId, @NotNull Long version) {
        service.delete(roleId, version);
        return Response.success();
    }
}
