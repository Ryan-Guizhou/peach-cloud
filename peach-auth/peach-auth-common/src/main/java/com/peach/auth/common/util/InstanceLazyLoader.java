package com.peach.auth.common.util;

import cn.hutool.extra.spring.SpringUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;


/**
 * 实例懒加载工具类。
 *
 * <p>以 {@link Class} 为 key 缓存单例实例，首次访问时通过 {@link Supplier} 或 Spring 容器创建，
 * 之后直接返回缓存实例，避免重复创建。适用于「创建成本较高、且全局只需一份」的实例。</p>
 *
 * <p>线程安全：使用 {@link ConcurrentHashMap} 存储，并通过双重检查锁（DCL）保证同一 Class 只被创建一次。</p>
 *
 * <p>典型用法：</p>
 * <pre>{@code
 * // 1. 从 Spring 容器获取（要求该类已注册为 Bean）
 * MyService service = InstanceLazyLoader.getInstance(MyService.class);
 *
 * // 2. 自定义创建逻辑
 * MyConfig config = InstanceLazyLoader.getInstance(MyConfig.class, () -> new MyConfig("default"));
 * }</pre>
 *
 * <p>注意：</p>
 * <ul>
 *     <li>缓存一旦写入不会主动失效，若实例需动态替换，应提供额外的移除/刷新方法；</li>
 *     <li>若 {@code supplier} 返回 {@code null}，当前实现不会缓存 null（每次都会重新创建），调用方应保证非 null；</li>
 *     <li>创建过程中抛出的异常会被包装为 {@link RuntimeException} 向上抛出，便于定位具体类。</li>
 * </ul>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
public final class InstanceLazyLoader {

    private static final Map<Class<?>, Object> INSTANCE_MAP = new ConcurrentHashMap<>();

    private InstanceLazyLoader() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 获取指定类型的实例，不存在时通过 {@code supplier} 创建并缓存（双重检查锁）。
     *
     * @param clazz    实例类型，作为缓存 key，不能为 null
     * @param supplier 实例创建逻辑，仅在缓存未命中时调用，不能为 null 且应返回非 null
     * @param <T>      实例类型
     * @return 缓存或新建的实例
     * @throws RuntimeException 创建过程中发生异常时抛出，包含目标类名
     */
    public static <T> T getInstance(Class<T> clazz, Supplier<? extends T> supplier) {
        Object instance = INSTANCE_MAP.get(clazz);
        if (instance == null) {
            synchronized (INSTANCE_MAP) {
                // 双重检查：防止并发下重复创建
                instance = INSTANCE_MAP.get(clazz);
                if (instance == null) {
                    try {
                        instance = supplier.get();
                        INSTANCE_MAP.put(clazz, instance);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create instance for class: " + clazz.getName(), e);
                    }
                }
            }
        }
        return clazz.cast(instance);
    }

    /**
     * 获取指定类型的实例，不存在时从 Spring 容器获取对应 Bean 并缓存。
     *
     * <p>要求 {@code clazz} 已注册为 Spring Bean，否则会抛出异常。</p>
     *
     * @param clazz 实例类型（同时作为 Spring Bean 类型与缓存 key），不能为 null
     * @param <T>   实例类型
     * @return 缓存或从 Spring 容器获取的 Bean 实例
     * @throws RuntimeException Spring 容器中不存在对应 Bean 或获取失败时抛出
     */
    public static <T> T getInstance(Class<T> clazz) {
        return getInstance(clazz, () -> {
            try {
                return SpringUtil.getBean(clazz);
            } catch (Exception e) {
                throw new RuntimeException("Failed to create instance for class: " + clazz.getName(), e);
            }
        });
    }
}
