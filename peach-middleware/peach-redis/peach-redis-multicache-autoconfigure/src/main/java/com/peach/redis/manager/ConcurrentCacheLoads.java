package com.peach.redis.manager;

import io.micrometer.core.instrument.Metrics;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * 仅合并同一进程内并发的缓存未命中回源，不保留结果。等待超时后独立加载。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29 08:46
 */
final class ConcurrentCacheLoads {

    /**
     * 记录本次回源的线程与共享结果，防止递归读取等待自身。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/29 08:46
     */
    private record Load(Thread owner, CompletableFuture<Object> result) {
    }

    private final ConcurrentHashMap<String, Load> active = new ConcurrentHashMap<>();

    void detach(String scope, String id) {
        if (scope == null) {
            active.clear();
        } else if (id == null) {
            active.keySet().removeIf(key -> key.startsWith(scope + ":"));
        } else {
            active.remove(scope + ":" + id);
        }
    }

    /**
     * 合并同进程同键的在途查询，等待超时后独立回源并传播加载异常。
     *
     * @param key 包含权限范围和类型的完整键
     * @param loader 原始查询动作
     * @param <T> 同键共享的结果类型
     * @return 加载结果，可变对象由调用者复制
     * @throws IllegalStateException 等待被中断或共享任务异常结束
     */
    @SuppressWarnings("unchecked")
    public <T> T load(String key, Supplier<T> loader) {
        Load mine = new Load(Thread.currentThread(), new CompletableFuture<>());
        Load current = active.putIfAbsent(key, mine);
        if (current == null) {
            try {
                T result = loader.get();
                mine.result().complete(result);
                return result;
            } catch (RuntimeException | Error failure) {
                mine.result().completeExceptionally(failure);
                throw failure;
            } finally {
                active.remove(key, mine);
            }
        }
        if (current.owner() == Thread.currentThread()) {
            return loader.get();
        }
        try {
            Object result = current.result().get(2, TimeUnit.SECONDS);
            Metrics.counter("peach.cache.load", "result", "shared").increment();
            return (T) result;
        } catch (TimeoutException timeout) {
            Metrics.counter("peach.cache.load", "result", "timeout").increment();
            return loader.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Cache load interrupted", interrupted);
        } catch (ExecutionException failure) {
            if (failure.getCause() instanceof RuntimeException exception) {
                throw exception;
            }
            if (failure.getCause() instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Cache load failed", failure.getCause());
        }
    }
}
