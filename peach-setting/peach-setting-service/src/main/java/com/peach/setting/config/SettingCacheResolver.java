package com.peach.setting.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.CacheOperationInvocationContext;
import org.springframework.cache.interceptor.SimpleCacheResolver;
import org.springframework.stereotype.Component;

import java.util.Collection;

/**
 * setting 模块缓存解析器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/7 12:20
 */
@Component("settingCacheResolver")
public class SettingCacheResolver extends SimpleCacheResolver {

    public SettingCacheResolver(CacheManager cacheManager) {
        super(cacheManager);
    }

    @Override
    public Collection<String> getCacheNames(CacheOperationInvocationContext<?> context) {
        String namespace = (String) context.getArgs()[0];
        return java.util.List.of(namespace);
    }
}
