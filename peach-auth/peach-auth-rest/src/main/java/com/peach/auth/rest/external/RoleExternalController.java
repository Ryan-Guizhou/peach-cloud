package com.peach.auth.rest.external;

import com.peach.common.constant.AuthApiConstant;
import lombok.RequiredArgsConstructor;

import com.peach.auth.service.IRoleService;
import com.peach.common.response.Response;
import com.peach.auth.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供可信业务服务查询角色信息，不承载后台维护动作。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 17:33
 */
@Slf4j
@RestController
@RequestMapping(AuthApiConstant.EXTERNAL_PREFIX)
@Tag(name = "角色管理外部接口")
@RequiredArgsConstructor
public class RoleExternalController {

    private final IRoleService roleService;

    @Operation(summary = "根据角色ID查询角色信息")
    @GetMapping(AuthApiConstant.ROLE_ROLE_ID)
    public Response selectById(@PathVariable("roleId") String roleId) {
        RoleVO roleVO = roleService.selectById(roleId);
        return Response.success(roleVO);
    }
}
