package com.peach.setting.rest.internal;

import com.peach.common.constant.SettingApiConstant;
import com.peach.common.response.Response;
import com.peach.setting.service.impl.SettingRuntimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 只读公共资源入口；禁止返回后台文案和业务参数集合。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:44
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(SettingApiConstant.RUNTIME_PREFIX)
public class SettingRuntimeController {

    private final SettingRuntimeService service;

    @GetMapping(SettingApiConstant.FRONTEND)
    public Response frontend() {
        return Response.success(service.frontend());
    }

    @GetMapping(SettingApiConstant.VERSION)
    public Response version() {
        return Response.success(service.version());
    }
}
