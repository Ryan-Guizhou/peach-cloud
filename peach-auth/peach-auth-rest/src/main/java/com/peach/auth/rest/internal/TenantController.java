package com.peach.auth.rest.internal;

import com.peach.auth.StatusCommand;
import com.peach.auth.dto.TenantDTO;
import com.peach.auth.group.TenantGroup;
import com.peach.auth.qo.TenantQO;
import com.peach.auth.service.ITenantService;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


/**
 * 租户管理。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Slf4j
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/tenant")
@Tag(name = "TenantController", description = "租户管理")
public class TenantController {

    private final ITenantService tenantService;

    @PostMapping("/pageList")
    @Operation(summary = "分页查询租户列表", description = "根据查询条件分页返回租户信息")
    public Response pageList(@Valid @RequestBody TenantQO query) {
        return Response.success(tenantService.pageList(query));
    }

    @GetMapping("/selectById")
    @Operation(summary = "根据ID查询租户详情", description = "根据租户唯一标识查询单个租户信息")
    public Response selectById(
            @Parameter(description = "租户ID，最大长度36", required = true)
            @RequestParam @NotBlank @Size(max = 36) String id) {
        return Response.success(tenantService.selectById(id));
    }

    @PostMapping("/add")
    @Operation(summary = "新增租户", description = "创建新租户，入参按新增分组校验")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'新增租户,租户信息为:['+#p0+']'")
    public Response add(@Validated(TenantGroup.InsertGroup.class) @RequestBody TenantDTO input) {
        tenantService.add(input);
        return Response.success();
    }

    @PostMapping("/update")
    @Operation(summary = "更新租户", description = "更新租户信息，入参按更新分组校验")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'变更租户,租户ID:['+#p0.id+']'")
    public Response update(@Validated(TenantGroup.UpdateGroup.class) @RequestBody TenantDTO input) {
        tenantService.update(input);
        return Response.success();
    }

    @PostMapping("/status")
    @Operation(summary = "变更租户状态", description = "根据ID与版本号（乐观锁）变更租户状态，可选值：PENDING/ACTIVE/SUSPENDED/CLOSED")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'变更租户状态,租户ID:['+#p0.id+']'")
    public Response status(@Valid @RequestBody StatusCommand input) {
        tenantService.status(input.getId(), input.getVersion(), input.getStatus());
        return Response.success();
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除租户", description = "根据ID与版本号（乐观锁）删除租户")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除租户,租户ID:['+#p0+']'")
    public Response delete(
            @RequestParam @NotBlank(message = "租户ID不能为空") @Size(max = 36, message = "租户ID，最大长度36") String id,
            @RequestParam @PositiveOrZero Long version) {
        tenantService.delete(id, version);
        return Response.success();
    }
}
