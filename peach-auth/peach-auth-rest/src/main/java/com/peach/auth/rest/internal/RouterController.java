package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import jakarta.validation.Valid;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.auth.group.RouterGroup;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.service.IRouterService;
import com.peach.common.response.Response;
import com.peach.auth.dto.RouterDTO;

import com.peach.auth.qo.RouterQO;
import com.peach.auth.vo.RouterVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 路由管理管理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:21
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AuthApiConstant.ROUTER_PREFIX)
@Tag(name = "RouterController", description = "路由管理管理")
public class RouterController {

    private final IRouterService routerService;

    @GetMapping(AuthApiConstant.SELECT_BY_ID)
    @Operation(summary = "根据路由ID查询路由信息")
    public Response selectById(String routerId) {
        RouterVO routerVO = routerService.selectById(routerId);
        return Response.success(routerVO);
    }

    @PostMapping(AuthApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询路由信息")
    public Response pageList(@Valid @RequestBody RouterQO routerQO) {
        PageInfo<RouterVO> pageInfo = routerService.pageList(routerQO);
        return Response.success(pageInfo);
    }

    @PostMapping(AuthApiConstant.ADD)
    @Operation(summary = "新增路由信息")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'新增路由信息,路由信息:['+#p0+']'")
    public Response add(@Validated({RouterGroup.InsertGroup.class})@RequestBody RouterDTO routerDTO) {
        routerService.add(routerDTO);
        return Response.success();
    }

    @DeleteMapping(AuthApiConstant.DEL_BY_ID)
    @Operation(summary = "根据ID删除路由信息")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
                 optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除路由信息,路由ID:['+#p0+']'")
    public Response delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String routerId) {
        routerService.delById(routerId);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.UPDATE_RELATIVE)
    @Operation(summary = "更新路由信息")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'跟新路由信息,路由ID:['+#p0+']'")
    public Response update(@Validated(RouterGroup.UpdateGroup.class) @RequestBody RouterDTO routerDTO) {
        routerService.update(routerDTO);
        return Response.success();
    }

}
