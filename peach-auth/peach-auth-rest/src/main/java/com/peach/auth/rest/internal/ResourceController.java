package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import jakarta.validation.Valid;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PeachGroup;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.annoation.UserOperLog;
import com.peach.auth.dto.ResourceDTO;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.qo.ResourceQO;
import com.peach.auth.service.IResouceService;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.response.Response;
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

import jakarta.validation.constraints.NotBlank;

/**
 * 资源管理。
 * 提供资源列表查询、单条查询以及基础增删改入口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/1 15:07
 */
@Slf4j
@Validated
@RestController
@RequestMapping(AuthApiConstant.RESOURCE_PREFIX)
@Tag(name = "ResourceController", description = "资源管理")
@RequiredArgsConstructor
public class ResourceController {

    private final IResouceService resourceService;

    @PostMapping(AuthApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询资源")
    public Response pageList(@Valid @RequestBody ResourceQO resourceQO) {
        PageInfo<ResourceVO> pageInfo = resourceService.pageList(resourceQO);
        return Response.success(pageInfo);
    }

    @GetMapping(AuthApiConstant.SELECT_BY_ID)
    @Operation(summary = "根据资源ID查询资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'根据ID查询资源信息,资源信息:['+#p0+']'")
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String resourceId) {
        ResourceVO resourceVO = resourceService.selectById(resourceId);
        return Response.success(resourceVO);
    }

    @PostMapping(AuthApiConstant.ADD)
    @Operation(summary = "新增资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'新增资源信息,资源信息:['+#p0+']'")
    public Response add(@Validated({PeachGroup.InsertGroup.class}) @RequestBody ResourceDTO resourceDTO) {
        resourceService.add(resourceDTO);
        return Response.success();
    }

    @DeleteMapping(AuthApiConstant.DEL_BY_ID)
    @Operation(summary = "根据资源ID删除资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除资源信息,资源ID:['+#p0+']'")
    public Response delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String resourceId) {
        resourceService.delById(resourceId);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.UPDATE)
    @Operation(summary = "更新资源")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'更新资源信息,资源信息:['+#p0+']'")
    public Response update(@Validated({PeachGroup.UpdateGroup.class}) @RequestBody ResourceDTO resourceDTO) {
        resourceService.update(resourceDTO);
        return Response.success();
    }
}
