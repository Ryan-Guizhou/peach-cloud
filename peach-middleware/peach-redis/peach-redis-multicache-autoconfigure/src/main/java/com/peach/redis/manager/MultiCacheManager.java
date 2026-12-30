package com.peach.redis.manager;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.peach.redis.config.MultiCacheConfig;
import com.peach.redis.spi.CachePolicyProvider;
import com.peach.redis.spi.CachePolicyProvider.Policy;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 动态名称仅占用轻量句柄。句柄淘汰不改变数据归属或其他节点的失效范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
public final class MultiCacheManager implements CacheManager {
    private final com.github.benmanes.caffeine.cache.Cache<String, Cache> handles =
            Caffeine.newBuilder().maximumSize(4096).build();
    private final CacheStore store;
    private final MultiCacheConfig config;
    private final List<CachePolicyProvider> providers;

    public MultiCacheManager(RedisTemplate<?, ?> redis, MultiCacheConfig config, String application,
                             List<CachePolicyProvider> providers, CacheInvalidations events) {
        this.config = config;
        this.providers = List.copyOf(providers);
        this.store = new CacheStore(redis, config, application, events, providers);
    }

    @Override
    public Cache getCache(String name) {
        if (name == null || name.isBlank() || name.length() > 512) {
            throw new IllegalArgumentException("Invalid cache name");
        }
        return handles.get(name, scope -> {
            Policy policy = new Policy(config.getLocal().getTtl(), config.getRedis().getTtl(), config.getNullTtl());
            for (CachePolicyProvider provider : providers) {
                policy = provider.resolve(scope, policy);
            }
            return new MultiCache(scope, store, policy);
        });
    }

    @Override
    public Collection<String> getCacheNames() {
        return Set.copyOf(handles.asMap().keySet());
    }

    public void clearLocal(String scope, String key) {
        store.invalidateLocal(scope, key);
    }

    public void clearAllLocal() {
        store.invalidateLocal(null, null);
    }

    public void retryPending() {
        store.retryPending();
    }
}
