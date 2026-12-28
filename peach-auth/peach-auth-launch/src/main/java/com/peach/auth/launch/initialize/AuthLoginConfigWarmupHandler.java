package com.peach.auth.launch.initialize;

import com.peach.auth.service.support.LoginInitConfigCache;
import com.peach.initialize.base.AbstractCacheWarmupHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 仅在明确启用时跨服务加载登录配置，不缓存未知版本的数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:58
 */
@Component
@RequiredArgsConstructor
public class AuthLoginConfigWarmupHandler extends AbstractCacheWarmupHandler {

    private final LoginInitConfigCache cache;
    private final ObjectProvider<CacheManager> cacheManagers;

    @Override
    public String taskName() {
        return "auth.login-config.warmup";
    }

    @Override
    public Integer executeOrder() {
        return 200;
    }

    @Override
    public boolean enabledByDefault() {
        return false;
    }

    @Override
    protected void warmUp() {
        Long version = cache.currentVersion();
        if (version == null) {
            throw new IllegalStateException("Setting version is unavailable");
        }
        var values = cache.load(version);
        if (values == null || values.isEmpty()) {
            throw new IllegalStateException("Login configuration is unavailable");
        }
        var catalog = cacheManagers.getObject().getCache(LoginInitConfigCache.CACHE);
        var hit = catalog == null ? null : catalog.get(version);
        if (hit == null || !(hit.get() instanceof Map<?, ?> stored) || stored.isEmpty()) {
            throw new IllegalStateException("Login configuration cache miss after warmup");
        }
    }
}
