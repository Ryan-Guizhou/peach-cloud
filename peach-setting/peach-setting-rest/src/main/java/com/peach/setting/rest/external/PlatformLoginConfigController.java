package com.peach.setting.rest.external;

import com.peach.common.response.Response;
import com.peach.setting.service.impl.PlatformLoginConfigService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录服务读取固定的公共展示配置，不暴露租户值集或通用任意配置查询。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:30
 */
@Indexed
@RestController
@RequiredArgsConstructor
@RequestMapping("/setting/internal/login-config")
public class PlatformLoginConfigController {
    private final PlatformLoginConfigService loginConfigService;

    @Operation(summary = "受信登录服务加载平台公开展示配置")
    @GetMapping("/{code}")
    public Response get(@PathVariable String code) {
        return Response.success(loginConfigService.get(code));
    }
}
