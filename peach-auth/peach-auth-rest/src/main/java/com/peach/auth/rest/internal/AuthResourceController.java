package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.annoation.UserOperLog;
import com.peach.auth.dto.RoleResourceAuthDTO;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.qo.AuthResourceQO;
import com.peach.auth.service.IAuthResourceService;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 角色资源授权。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 21:10
 */
@Slf4j
@Validated
@RestController
@RequestMapping(AuthApiConstant.AUTH_RESOURCE_PREFIX)
@Tag(name = "AuthResourceController", description = "角色资源授权")
@RequiredArgsConstructor
public class AuthResourceController {

    private final IAuthResourceService authResourceService;

    @PostMapping(AuthApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询角色资源授权")
    public Response pageList(@Valid @RequestBody AuthResourceQO authResourceQO) {
        PageInfo<AuthResourceVO> pageInfo = authResourceService.pageList(authResourceQO);
        return Response.success(pageInfo);
    }

    @PostMapping(AuthApiConstant.SAVE_ROLE_RESOURCES)
    @Operation(summary = "保存角色资源授权")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO,
            optContent = "'保存角色资源授权,角色编码:['+#p0.partyCode+']'")
    public Response saveRoleResources(@Validated @RequestBody RoleResourceAuthDTO roleResourceAuthDTO) {
        authResourceService.saveRoleResources(roleResourceAuthDTO);
        return Response.success();
    }
}
