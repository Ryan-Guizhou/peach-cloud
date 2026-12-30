package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import jakarta.validation.Valid;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PeachGroup;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.annoation.UserOperLog;
import com.peach.auth.dto.UserDTO;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.qo.UserQO;
import com.peach.auth.service.IUserService;
import com.peach.auth.vo.UserVO;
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
 * 用户管理。
 * 提供用户列表查询、单条查询以及基础增删改入口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/1 15:07
 */
@Slf4j
@Validated
@RestController
@RequestMapping(AuthApiConstant.USER_PREFIX)
@Tag(name = "UserController", description = "用户管理")
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;

    @Operation(summary = "查询用户列表")
    @PostMapping(AuthApiConstant.PAGE_LIST)
    public Response pageList(@Valid @RequestBody UserQO userQO) {
        PageInfo<UserVO> pageInfo = userService.pageList(userQO);
        return Response.success(pageInfo);
    }

    @Operation(summary = "根据用户ID查询用户信息")
    @GetMapping(AuthApiConstant.SELECT_BY_ID)
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId) {
        UserVO userVO = userService.selectUserById(userId);
        return Response.success(userVO);
    }

    @Operation(summary = "新增用户")
    @PostMapping(AuthApiConstant.ADD)
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增用户,账号:['+#p0.userCode+']'")
    public Response add(@Validated({PeachGroup.InsertGroup.class}) @RequestBody UserDTO userDTO) {
        userService.add(userDTO);
        return Response.success();
    }

    @Operation(summary = "根据用户ID删除用户")
    @DeleteMapping(AuthApiConstant.DEL_BY_ID)
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除用户信息,用户ID:['+#p0+']'")
    public Response delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId) {
        userService.delById(userId);
        return Response.success();
    }

    @Operation(summary = "更新用户")
    @PostMapping(AuthApiConstant.UPDATE)
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'更新用户,ID:['+#p0.userId+']'")
    public Response update(@Validated({PeachGroup.UpdateGroup.class}) @RequestBody UserDTO userDTO) {
        userService.update(userDTO);
        return Response.success();
    }

}
