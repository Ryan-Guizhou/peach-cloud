package com.peach.setting.service.support;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 查询形状和类型参与键编码，目录名称由平台解析器按实际业务范围选择。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Component
public class SettingCatalogCache {
    @Cacheable(cacheResolver = "settingCacheResolver", key = "#p1", sync = true)
    public <T> T read(String namespace, String key, Supplier<T> loader) {
        return loader.get();
    }

    @Cacheable(cacheResolver = "settingCacheResolver", key = "#p1", sync = true)
    public <T> List<T> readList(String namespace, String key, Supplier<List<T>> loader) {
        List<T> items = loader.get();
        return items == null ? null : new ArrayList<>(items);
    }
}
