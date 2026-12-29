package com.peach.setting.service.support;

import com.peach.redis.manager.ConcurrentCacheLoads;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 按调用方已经确定的版本键合并回源，缓存原始目录快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29 10:28
 */
@Component
class SettingCatalogCache {

    private final ConcurrentCacheLoads loads = new ConcurrentCacheLoads();

    /**
     * 缓存非空单项，事务内不与其他线程共享回源结果。
     *
     * @param key 包含版本和类型的完整键
     * @param loader 单项查询
     * @param <T> 目录项类型
     * @return 仅供内部只读的缓存项
     */
    @Cacheable(cacheNames = SettingVersionCache.CATALOG, cacheResolver = "settingCacheResolver",
            key = "#p0", unless = "#result == null")
    public <T> T read(String key, Supplier<T> loader) {
        return TransactionSynchronizationManager.isActualTransactionActive() ? loader.get() : loads.load(key, loader);
    }

    /**
     * 缓存非空列表，避免把分页容器带入缓存。
     *
     * @param key 包含版本和类型的完整键
     * @param loader 列表查询
     * @param <T> 列表元素类型
     * @return 内部只读的目录列表
     */
    @Cacheable(cacheNames = SettingVersionCache.CATALOG, cacheResolver = "settingCacheResolver",
            key = "#p0", unless = "#result == null || #result.isEmpty()")
    public <T> List<T> readList(String key, Supplier<List<T>> loader) {
        List<T> items = TransactionSynchronizationManager.isActualTransactionActive()
                ? loader.get() : loads.load(key, loader);
        return items == null ? null : new ArrayList<>(items);
    }
}
