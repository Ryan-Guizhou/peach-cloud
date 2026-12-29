package com.peach.fileservice.service.support;

import com.peach.redis.manager.CatalogCacheErrorHandler;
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
public class StorageCacheConfiguration implements CachingConfigurer {

    @Override
    public CacheErrorHandler errorHandler() {
        return new CatalogCacheErrorHandler(StorageInstanceCache.CACHE);
    }
}
