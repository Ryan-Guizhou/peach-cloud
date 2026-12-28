package com.peach.setting.config;

import com.peach.redis.manager.CatalogCacheErrorHandler;
import com.peach.setting.service.support.SettingVersionCache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

/**
 * 仅目录缓存的读取和回填允许降级，认证和业务写入异常继续传播。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 18:01
 */
@Configuration(proxyBeanMethods = false)
public class SettingCacheConfiguration implements CachingConfigurer {

    @Override
    public CacheErrorHandler errorHandler() {
        return new CatalogCacheErrorHandler(SettingVersionCache.CATALOG);
    }
}
