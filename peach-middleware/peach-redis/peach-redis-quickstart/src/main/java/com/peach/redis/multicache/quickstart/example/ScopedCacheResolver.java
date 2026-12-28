package com.peach.redis.multicache.quickstart.example;

import com.peach.redis.manager.MultiCacheManager;
import org.springframework.cache.interceptor.CacheOperationInvocationContext;
import org.springframework.cache.interceptor.SimpleCacheResolver;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

/**
 * 按有限业务域选择缓存，避免为每个用户创建一个缓存实例。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Component("scopedCacheResolver")
public class ScopedCacheResolver extends SimpleCacheResolver {

    /**
     * 允许参与缓存路由的业务范围。
     */
    private static final Set<String> SCOPES = Set.of("catalog", "inventory");

    public ScopedCacheResolver(MultiCacheManager cacheManager) {
        super(cacheManager);
    }

    @Override
    protected Collection<String> getCacheNames(CacheOperationInvocationContext<?> context) {
        String scope = (String) context.getArgs()[0];
        if (scope == null || !SCOPES.contains(scope)) {
            throw new IllegalArgumentException("Unsupported quickstart cache scope");
        }
        return context.getOperation().getCacheNames().stream()
                .map(name -> name + ":" + scope).toList();
    }
}
