package com.peach.setting.launch.initialize;

import com.peach.initialize.base.AbstractCacheWarmupHandler;
import com.peach.setting.service.support.SettingCatalogWarmupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 通过公开值集入口预热平台登录配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:58
 */
@Component
@RequiredArgsConstructor
public class SettingLoginConfigWarmupHandler extends AbstractCacheWarmupHandler {

    private final SettingCatalogWarmupService service;

    @Override
    public String taskName() {
        return "setting.login-config.warmup";
    }

    @Override
    public Integer executeOrder() {
        return 200;
    }

    @Override
    protected void warmUp() {
        service.warmLoginOptions();
    }
}
