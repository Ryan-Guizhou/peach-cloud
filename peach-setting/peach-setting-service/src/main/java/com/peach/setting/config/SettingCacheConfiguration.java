package com.peach.setting.config;

import com.peach.setting.service.support.SettingVersionCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.serializer.SerializationException;

/**
 * 只有目录缓存允许读写故障降级。数据库版本查询、业务异常和发布失败仍向调用方报告。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class SettingCacheConfiguration implements CachingConfigurer {

    @Override
    public CacheErrorHandler errorHandler() {
        return new SimpleCacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                handleCatalogFailure(cache, "read", exception);
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
                handleCatalogFailure(cache, "write", exception);
            }
        };
    }

    private void handleCatalogFailure(Cache cache, String operation, RuntimeException exception) {
        if (!SettingVersionCache.CATALOG.equals(cache.getName())
                || !(exception instanceof DataAccessException || exception instanceof SerializationException)) {
            throw exception;
        }
        log.warn("Catalog cache {} failed, reason={}", operation, exception.getClass().getSimpleName());
    }
}
