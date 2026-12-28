package com.peach.setting.launch.initialize;

import com.peach.setting.service.support.SettingCatalogWarmupService;
import org.springframework.stereotype.Component;

/**
 * 按运维指定的热点编码预热平台字典。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 11:00
 */
@Component
public class SettingDictionaryWarmupHandler extends AbstractCatalogWarmupHandler {

    public SettingDictionaryWarmupHandler(SettingCacheWarmupProperties properties, SettingCatalogWarmupService service) {
        super(properties.getDictionaryCodes().stream(), service::warmDictionary);
    }

    @Override
    public String taskName() {
        return "setting.dictionary.warmup";
    }

    @Override
    public Integer executeOrder() {
        return 300;
    }
}
