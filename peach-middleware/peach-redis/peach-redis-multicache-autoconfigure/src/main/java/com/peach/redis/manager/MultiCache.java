package com.peach.redis.manager;

import com.peach.redis.spi.CachePolicyProvider.Policy;
import org.springframework.cache.Cache;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.Callable;

/**
 * Spring Cache 逻辑视图。业务回源经同步加载入口，事务内不共享数据库快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
final class MultiCache implements Cache {
    private final String name;
    private final CacheStore store;
    private final Policy policy;

    MultiCache(String name, CacheStore store, Policy policy) {
        this.name = name;
        this.store = store;
        this.policy = policy;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Object getNativeCache() {
        return this;
    }

    @Override
    public ValueWrapper get(Object key) {
        return inTransaction() ? null : store.lookup(name, key, policy);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Class<T> type) {
        ValueWrapper result = get(key);
        Object value = result == null ? null : result.get();
        if (type != null && value != null && !type.isInstance(value)) {
            throw new IllegalStateException("Cached value type mismatch");
        }
        return (T) value;
    }

    @Override
    public <T> T get(Object key, Callable<T> loader) {
        return inTransaction() ? invoke(key, loader) : store.load(name, key, policy, () -> invoke(key, loader));
    }

    private <T> T invoke(Object key, Callable<T> loader) {
        try {
            return loader.call();
        } catch (Exception failure) {
            throw new ValueRetrievalException(key, loader, failure);
        }
    }

    @Override
    public void put(Object key, Object value) {
        if (inTransaction()) {
            // 提交后失效，避免并发提交的回调把旧对象覆盖到新数据上。
            if (!TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
                evict(key);
            }
        } else if (value == null && policy.nullTtl().isZero()) {
            evict(key);
        } else {
            store.put(name, key, value, policy, false);
        }
    }

    @Override
    public ValueWrapper putIfAbsent(Object key, Object value) {
        requireImmediate();
        if (value == null && policy.nullTtl().isZero()) {
            throw new IllegalArgumentException("Null caching disabled");
        }
        return store.put(name, key, value, policy, true);
    }

    @Override
    public void evict(Object key) {
        store.remove(name, key, inTransaction());
    }

    @Override
    public void clear() {
        store.remove(name, null, inTransaction());
    }

    @Override
    public boolean evictIfPresent(Object key) {
        requireImmediate();
        return store.remove(name, key, false);
    }

    @Override
    public boolean invalidate() {
        requireImmediate();
        return store.remove(name, null, false);
    }

    private void requireImmediate() {
        if (inTransaction()) {
            throw new IllegalStateException("Immediate cache operations require a non-transactional caller");
        }
    }

    private boolean inTransaction() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }
}
