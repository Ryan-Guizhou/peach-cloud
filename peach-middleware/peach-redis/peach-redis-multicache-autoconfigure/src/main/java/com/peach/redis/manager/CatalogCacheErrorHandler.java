package com.peach.redis.manager;

import io.micrometer.core.instrument.Metrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.serializer.SerializationException;

/**
 * 仅允许指定的可回源目录在缓存读写故障时降级，失效和其他缓存异常继续传播。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 18:01
 */
@Slf4j
@RequiredArgsConstructor
public final class CatalogCacheErrorHandler extends SimpleCacheErrorHandler {
    private final String catalog;

    @Override
    public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
        handleCatalogFailure(cache, "read", exception);
    }

    @Override
    public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
        handleCatalogFailure(cache, "write", exception);
    }

    /**
     * 仅对允许回源的目录统计缓存异常，其他异常继续交给调用方。
     */
    private void handleCatalogFailure(Cache cache, String operation, RuntimeException exception) {
        if (!catalog.equals(cache.getName())
                || !(exception instanceof DataAccessException || exception instanceof SerializationException)) {
            throw exception;
        }
        Metrics.counter("peach.cache.failure", "operation", operation).increment();
        log.warn("Catalog cache {} failed, reason={}", operation, exception.getClass().getSimpleName());
    }
}
