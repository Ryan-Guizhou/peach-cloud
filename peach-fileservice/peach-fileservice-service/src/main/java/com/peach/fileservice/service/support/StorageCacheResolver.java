package com.peach.fileservice.service.support;

import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.CacheOperationInvocationContext;
import org.springframework.cache.interceptor.SimpleCacheResolver;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * 仅接收服务层已校验的机构范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Component
public final class StorageCacheResolver extends SimpleCacheResolver {
    public StorageCacheResolver(CacheManager manager) {
        super(manager);
    }

    @Override
    protected Collection<String> getCacheNames(CacheOperationInvocationContext<?> context) {
        String name = context.getOperation().getCacheNames().iterator().next();
        return List.of(name + ":" + context.getArgs()[0]);
    }
}
