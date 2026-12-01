package com.peach.auth.rest.internal;

import com.peach.auth.dto.PlatformMenuDTO;
import com.peach.auth.dto.PlatformRouterDTO;
import com.peach.auth.qo.PlatformCatalogQO;
import com.peach.auth.service.impl.PlatformNavigationService;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台全局导航管理接口，与租户历史私有菜单及路由入口分离。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:51
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/platform/catalog")
@Tag(name = "PlatformNavigationController", description = "平台全局菜单与路由")
public class PlatformNavigationController {

    private final PlatformNavigationService navigationService;

    @PostMapping("/menu/pageList")
    @Operation(summary = "分页查询全局菜单")
    public Response menuPage(@Validated @RequestBody PlatformCatalogQO query) {
        return Response.success(navigationService.menuPage(query));
    }

    @GetMapping("/menu/selectById")
    @Operation(summary = "查询全局菜单")
    public Response selectMenu(@NotBlank(message = "ID must not be blank") String id) {
        return Response.success(navigationService.selectMenu(id));
    }

    @PostMapping("/menu/add")
    @Operation(summary = "新增全局菜单")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增全局菜单定义'")
    public Response addMenu(@Validated @RequestBody PlatformMenuDTO input) {
        navigationService.addMenu(input);
        return Response.success();
    }

    @PostMapping("/menu/update")
    @Operation(summary = "修改全局菜单")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'修改全局菜单定义'")
    public Response updateMenu(@Validated @RequestBody PlatformMenuDTO input) {
        navigationService.updateMenu(input);
        return Response.success();
    }

    @DeleteMapping("/menu/delete")
    @Operation(summary = "删除全局菜单")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'删除全局菜单定义'")
    public Response deleteMenu(@NotBlank(message = "ID must not be blank") String id, @NotNull @PositiveOrZero Long version) {
        navigationService.deleteMenu(id, version);
        return Response.success();
    }

    @PostMapping("/router/pageList")
    @Operation(summary = "分页查询全局路由")
    public Response routerPage(@Validated @RequestBody PlatformCatalogQO query) {
        return Response.success(navigationService.routerPage(query));
    }

    @GetMapping("/router/selectById")
    @Operation(summary = "查询全局路由")
    public Response selectRouter(@NotBlank(message = "ID must not be blank") String id) {
        return Response.success(navigationService.selectRouter(id));
    }

    @PostMapping("/router/add")
    @Operation(summary = "新增全局路由")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增全局路由定义'")
    public Response addRouter(@Validated @RequestBody PlatformRouterDTO input) {
        navigationService.addRouter(input);
        return Response.success();
    }

    @PostMapping("/router/update")
    @Operation(summary = "修改全局路由")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'修改全局路由定义'")
    public Response updateRouter(@Validated @RequestBody PlatformRouterDTO input) {
        navigationService.updateRouter(input);
        return Response.success();
    }

    @DeleteMapping("/router/delete")
    @Operation(summary = "删除全局路由")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'删除全局路由定义'")
    public Response deleteRouter(@NotBlank(message = "ID must not be blank") String id, @NotNull @PositiveOrZero Long version) {
        navigationService.deleteRouter(id, version);
        return Response.success();
    }
}
