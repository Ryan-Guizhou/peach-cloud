package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import com.github.pagehelper.PageInfo;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.auth.dto.RoleDTO;
import com.peach.auth.dto.RoleWorkspaceDTO;
import com.peach.auth.qo.RoleQO;
import com.peach.auth.service.IRoleService;
import com.peach.auth.service.impl.RoleWorkspaceService;
import com.peach.auth.vo.RoleVO;
import com.peach.common.PeachGroup;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * 角色管理。
 * 提供角色列表查询、单条查询以及基础增删改入口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/1 15:07
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AuthApiConstant.ROLE_PREFIX)
@Tag(name = "RoleController", description = "角色管理")
public class RoleController {

    private final IRoleService roleService;

    private final RoleWorkspaceService workspace;

    @GetMapping(AuthApiConstant.WORKSPACE)
    @Operation(summary = "查询角色功能和资源完整快照")
    public Response workspace(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String roleId) {
        return Response.success(workspace.get(roleId));
    }

    @GetMapping(AuthApiConstant.MEMBERS)
    @Operation(summary = "查询角色成员和可选用户")
    public Response members(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String roleId) {
        return Response.success(workspace.members(roleId));
    }

    @PostMapping(AuthApiConstant.SAVE_GRANTS)
    @Operation(summary = "保存角色功能与资源授权")
    @UserOperLog(optContent = "角色功能与资源授权")
    public Response saveGrants(@Validated @RequestBody RoleWorkspaceDTO input) {
        workspace.saveGrants(input);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.CALIBRATE)
    @Operation(summary = "预览失效或越界授权，不写库")
    public Response calibrate(@Validated @RequestBody RoleWorkspaceDTO input) {
        return Response.success(workspace.calibrate(input));
    }

    @PostMapping(AuthApiConstant.SAVE_MEMBERS)
    @Operation(summary = "保存角色成员")
    @UserOperLog(optContent = "角色成员维护")
    public Response saveMembers(@Validated @RequestBody RoleWorkspaceDTO input) {
        workspace.saveMembers(input);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.SAVE_DEFAULT)
    @Operation(summary = "保存角色默认菜单")
    @UserOperLog(optContent = "角色默认菜单设置")
    public Response saveDefault(@Validated @RequestBody RoleWorkspaceDTO input) {
        workspace.saveDefault(input);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询角色")
    public Response pageList(@Valid @RequestBody RoleQO roleQO) {
        PageInfo<RoleVO> pageInfo = roleService.pageList(roleQO);
        return Response.success(pageInfo);
    }

    @GetMapping(AuthApiConstant.SELECT_BY_ID)
    @Operation(summary = "根据角色ID查询角色")
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String roleId) {
        RoleVO roleVO = roleService.selectById(roleId);
        return Response.success(roleVO);
    }

    @PostMapping(AuthApiConstant.ADD)
    @Operation(summary = "新增角色")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增角色信息,角色信息:['+#p0+']'")
    public Response add(@Validated({PeachGroup.InsertGroup.class}) @RequestBody RoleDTO roleDTO) {
        roleService.add(roleDTO);
        return Response.success();
    }

    @DeleteMapping(AuthApiConstant.DEL_BY_ID)
    @Operation(summary = "根据角色ID删除角色")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除角色信息,角色ID:['+#p0+']'")
    public Response delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String roleId) {
        roleService.delById(roleId);
        return Response.success();
    }

    @PostMapping(AuthApiConstant.UPDATE)
    @Operation(summary = "更新角色")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'更新角色信息,角色信息:['+#p0+']'")
    public Response update(@Validated({PeachGroup.UpdateGroup.class}) @RequestBody RoleDTO roleDTO) {
        roleService.update(roleDTO);
        return Response.success();
    }
}
