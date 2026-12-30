package com.peach.redis.multicache.quickstart.example;

import org.springframework.cache.CacheManager;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 展示动态缓存解析与手动失效使用同一缓存名和键；查询返回固定演示数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Service
@RequiredArgsConstructor
public class ScopedCacheExample {

    private final CacheManager cacheManager;

    /**
     * 通过 Spring 代理调用；生产实现应在此查询权威数据源。
     *
     * @param scope catalog 或 inventory
     * @param productId 演示商品标识
     * @return 演示商品描述
     */
    @Cacheable(sync = true, cacheNames = "scoped-product", key = "#productId", cacheResolver = "scopedCacheResolver")
    public String find(String scope, String productId) {
        return scope + ":" + productId;
    }

    /**
     * 注解失效同样必须经 Spring 代理调用。
     *
     * @param scope catalog 或 inventory
     * @param productId 演示商品标识
     */
    @CacheEvict(cacheNames = "scoped-product", key = "#productId", cacheResolver = "scopedCacheResolver")
    public void evict(String scope, String productId) {
        // Cache eviction is applied by the Spring interceptor.
    }

    /**
     * 手动失效与注解入口共享缓存名、键及有限业务域。
     *
     * @param scope catalog 或 inventory
     * @param productId 演示商品标识
     */
    public void evictManually(String scope, String productId) {
        if (!"catalog".equals(scope) && !"inventory".equals(scope)) {
            throw new IllegalArgumentException("Unsupported quickstart cache scope");
        }
        Cache cache = Objects.requireNonNull(cacheManager.getCache("scoped-product:" + scope),
                "Quickstart cache must be configured");
        cache.evict(productId);
    }
}
