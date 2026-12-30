package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import jakarta.validation.Valid;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PeachGroup;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.annoation.UserOperLog;
import com.peach.auth.dto.FunctionDTO;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.service.IFunctionService;
import com.peach.auth.vo.FunctionVO;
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
 * 功能定义。
 * 提供功能列表查询、单条查询以及基础增删改入口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/1 15:07
 */
@Slf4j
@Validated
@RestController
@RequestMapping(AuthApiConstant.FUNCTION_PREFIX)
@Tag(name = "FunctionController", description = "功能定义")
@RequiredArgsConstructor
public class FunctionController {

    private final IFunctionService functionService;

    @PostMapping(AuthApiConstant.LIST)
    @Operation(summary = "查询完整功能树定义节点")
    public Response definitionTree() {
        return Response.success(functionService.definitionTree());
    }

    @PostMapping(AuthApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询功能")
    public Response pageList(@Valid @RequestBody FunctionQO functionQO) {
        PageInfo<FunctionVO> pageInfo = functionService.pageList(functionQO);
        return Response.success(pageInfo);
    }

    @GetMapping(AuthApiConstant.SELECT_BY_ID)
    @Operation(summary = "根据功能ID查询功能")
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String funcId) {
        FunctionVO functionVO = functionService.selectById(funcId);
        return Response.success(functionVO);
    }

    @PostMapping(AuthApiConstant.ADD)
    @Operation(summary = "新增功能")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增功能信息,功能信息:['+#p0+']'")
    public Response add(@Validated({PeachGroup.InsertGroup.class}) @RequestBody FunctionDTO functionDTO) {
        functionService.add(functionDTO);
        return Response.success();
    }

    @DeleteMapping(AuthApiConstant.DEL_BY_ID)
    @Operation(summary = "根据功能ID删除功能")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除功能信息,功能ID:['+#p0+']'")
    public Response delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String funcId) {
        functionService.delById(funcId);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.UPDATE)
    @Operation(summary = "更新功能")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'更新功能信息,功能信息:['+#p0+']'")
    public Response update(@Validated({PeachGroup.UpdateGroup.class}) @RequestBody FunctionDTO functionDTO) {
        functionService.update(functionDTO);
        return Response.success();
    }
}
