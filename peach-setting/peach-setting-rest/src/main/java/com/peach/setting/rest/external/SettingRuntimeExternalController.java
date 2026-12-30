package com.peach.setting.rest.external;

import com.peach.common.constant.SettingApiConstant;
import cn.dev33.satoken.same.SaSameUtil;
import com.peach.common.response.Response;
import com.peach.setting.service.impl.SettingRuntimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供可信业务服务读取平台配置版本，不返回后台文案和业务参数集合。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 15:00
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(SettingApiConstant.EXTERNAL_PREFIX + SettingApiConstant.RUNTIME_SEGMENT)
@Tag(name = "SettingRuntimeExternalController", description = "配置版本外部接口")
public class SettingRuntimeExternalController {

    private final SettingRuntimeService service;

    @GetMapping(SettingApiConstant.VERSION)
    @Operation(summary = "查询平台配置版本")
    public Response version() {
        SaSameUtil.checkCurrentRequestToken();
        return Response.success(service.version());
    }
}
