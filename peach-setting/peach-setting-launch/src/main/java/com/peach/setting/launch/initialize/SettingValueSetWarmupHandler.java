package com.peach.setting.launch.initialize;

import com.peach.setting.service.IValueSetService;
import com.peach.setting.service.support.SettingCatalogWarmupService;
import org.springframework.stereotype.Component;

/**
 * 按运维指定的热点编码预热平台普通值集。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 11:00
 */
@Component
public class SettingValueSetWarmupHandler extends AbstractCatalogWarmupHandler {

    public SettingValueSetWarmupHandler(SettingCacheWarmupProperties properties, SettingCatalogWarmupService service) {
        super(properties.getValueSetCodes().stream()
                .filter(code -> code != null && !IValueSetService.LOGIN_CONFIG_CODE.equals(code.trim())), service::warmValueSet);
    }

    @Override
    public String taskName() {
        return "setting.value-set.warmup";
    }

    @Override
    public Integer executeOrder() {
        return 400;
    }
}
