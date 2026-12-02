package com.peach.auth.rest.internal;

import com.peach.auth.dto.AuthorizationEvaluateDTO;
import com.peach.auth.service.impl.DataAuthorizationService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 授权路径编译入口；不是匿名接口，不接受调用方指定用户或租户。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/authorization")
@Tag(name = "AuthorizationController", description = "业务授权编译")
public class AuthorizationController {
    private final DataAuthorizationService service;

    @PostMapping("/evaluate")
    @Operation(summary = "编译当前用户的注册业务操作权限")
    public Response evaluate(@Validated @RequestBody AuthorizationEvaluateDTO input) {
        return Response.success(service.authorize(input.getBusinessCode(), input.getOperationCode()));
    }
}
