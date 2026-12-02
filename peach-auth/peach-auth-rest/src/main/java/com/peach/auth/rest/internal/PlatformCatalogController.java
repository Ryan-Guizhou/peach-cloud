package com.peach.auth.rest.internal;

import com.peach.auth.dto.PlatformFunctionDTO;
import com.peach.auth.dto.PlatformResourceDTO;
import com.peach.auth.qo.PlatformCatalogQO;
import com.peach.auth.service.impl.PlatformCatalogService;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 平台全局目录管理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/platform/catalog")
@Tag(name = "PlatformCatalogController", description = "平台全局功能资源目录")
public class PlatformCatalogController {

    private final PlatformCatalogService catalogService;

    @PostMapping("/function/pageList")
    @Operation(summary = "查询全局功能")
    public Response functionPage(@Validated @RequestBody PlatformCatalogQO query) {
        return Response.success(catalogService.functionPage(query));
    }

    @PostMapping("/resource/pageList")
    @Operation(summary = "查询全局资源")
    public Response resourcePage(@Validated @RequestBody PlatformCatalogQO query) {
        return Response.success(catalogService.resourcePage(query));
    }

    @PostMapping("/function/add")
    @Operation(summary = "新增全局功能")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增全局功能定义'")
    public Response addFunction(@Validated @RequestBody PlatformFunctionDTO input) {
        catalogService.addFunction(input);
        return Response.success();
    }

    @PostMapping("/function/update")
    @Operation(summary = "修改全局功能")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'修改全局功能定义'")
    public Response updateFunction(@Validated @RequestBody PlatformFunctionDTO input) {
        catalogService.updateFunction(input);
        return Response.success();
    }

    @DeleteMapping("/function/delete")
    @Operation(summary = "删除全局功能")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'删除全局功能定义'")
    public Response deleteFunction(@NotBlank String id, @PositiveOrZero Long version) {
        catalogService.deleteFunction(id, version);
        return Response.success();
    }

    @PostMapping("/resource/add")
    @Operation(summary = "新增全局资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增全局资源定义'")
    public Response addResource(@Validated @RequestBody PlatformResourceDTO input) {
        catalogService.addResource(input);
        return Response.success();
    }

    @PostMapping("/resource/update")
    @Operation(summary = "修改全局资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'修改全局资源定义'")
    public Response updateResource(@Validated @RequestBody PlatformResourceDTO input) {
        catalogService.updateResource(input);
        return Response.success();
    }

    @DeleteMapping("/resource/delete")
    @Operation(summary = "删除全局资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'删除全局资源定义'")
    public Response deleteResource(@NotBlank String id, @PositiveOrZero Long version) {
        catalogService.deleteResource(id, version);
        return Response.success();
    }
}
