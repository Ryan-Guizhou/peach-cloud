package com.peach.setting.service.support;

import com.peach.common.exception.BusinessException;
import com.peach.setting.dao.SettingRevisionDao;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Supplier;

/**
 * 以数据库已提交版本隔离缓存，旧查询回填不会污染新版本。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:29
 */
@Component
@RequiredArgsConstructor
public class SettingVersionCache {

    private final SettingCatalogCache catalog;

    /**
     * 平台配置目录的多级缓存名称。
     */
    public static final String CATALOG = "peach-setting-catalog";
    /**
     * 平台字典列表的缓存命名空间。
     */
    public static final String DICT_ITEMS = "dictItemDao";
    /**
     * 平台普通值集列表的缓存命名空间。
     */
    public static final String VALUE_SET_ITEMS = "valueSetItemDao";
    /**
     * 登录页公开参数独立于普通值集。
     */
    public static final String LOGIN_OPTIONS = "publicLoginConfig";
    /**
     * 进程内复用数据库版本的窗口，单位纳秒。
     */
    private static final long VERSION_REUSE_NANOS = 100_000_000L;

    private volatile Version cached;

    private final SettingRevisionDao revisionDao;

    private final SettingRevisionPublisher publisher;

    /**
     * 版本和读取起点一起发布，写事务不得将未提交版本传播到其他线程。
     */
    public long version() {
        if (!cacheAllowed()) {
            return revisionDao.selectVersion();
        }
        Version local = cached;
        if (local != null && System.nanoTime() - local.readAt() < VERSION_REUSE_NANOS) {
            return local.value();
        }
        return reload();
    }

    /**
     * 在互斥区二次确认版本窗口，避免并发回源放大。
     */
    private synchronized long reload() {
        long now = System.nanoTime();
        if (cached == null || now - cached.readAt() >= VERSION_REUSE_NANOS) {
            cached = new Version(revisionDao.selectVersion(), now);
        }
        return cached.value();
    }

    private synchronized void invalidate() {
        cached = null;
    }

    /**
     * 本地版本短期快照。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/27 17:57
     */
    private record Version(long value, long readAt) {
    }

    /**
     * 按同一版本键读取公共配置并隔离可变视图，写事务内直接查询。
     *
     * @param namespace 业务命名空间
     * @param identity 查询条件标识
     * @param type 配置视图类型
     * @param loader 原始查询动作
     * @param <T> 目录项类型
     * @return 单项视图副本，未命中时为空
     */
    public <T> T read(String namespace, String identity, Class<T> type, Supplier<T> loader) {
        return cacheAllowed() ? copy(catalog.read(key(namespace, "object", type, identity), loader), type)
                : loader.get();
    }

    /**
     * 按同一版本键读取公共配置并隔离可变视图，写事务内直接查询。
     *
     * @param namespace 业务命名空间
     * @param identity 查询条件标识
     * @param type 配置视图类型
     * @param loader 原始查询动作
     * @param <T> 目录项类型
     * @return 列表和各目录项的独立副本，缺失时为空
     */
    public <T> List<T> readList(String namespace, String identity, Class<T> type, Supplier<List<T>> loader) {
        if (!cacheAllowed()) {
            return loader.get();
        }
        List<T> items = catalog.readList(key(namespace, "list", type, identity), loader);
        if (items == null) {
            return null;
        }
        List<T> copies = new ArrayList<>(items.size());
        items.forEach(item -> copies.add(copy(item, type)));
        return copies;
    }

    /**
     * 写事务直接查询数据库，防止未提交的数据被共享。
     */
    public boolean cacheAllowed() {
        return !TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly();
    }

    /**
     * 必须由业务事务调用，提交失败时版本一并回滚。
     */
    public void changed() {
        if (revisionDao.increaseVersion() != 1) {
            throw new BusinessException("Setting revision is missing");
        }
        TransactionUtils.runAfterCommit(() -> {
            invalidate();
            publisher.publish();
        });
    }

    /**
     * 同时隔离查询形状和返回类型，业务编码与主键相同也不会共用缓存。
     *
     * @param namespace 业务命名空间
     * @param shape 单条或列表
     * @param type 返回元素类型
     * @param identity 查询标识
     * @return 当前版本的缓存键
     */
    public String key(String namespace, String shape, Class<?> type, String identity) {
        try {
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(identity.getBytes(StandardCharsets.UTF_8)));
            return version() + ":" + namespace + ":" + shape + ":" + type.getName() + ":" + digest;
        } catch (NoSuchAlgorithmException exception) {
            throw new BusinessException("Setting cache digest is unavailable");
        }
    }

    /**
     * 为调用方复制目录项，避免修改缓存中的视图对象。嵌套选项由值集解析器复制。
     *
     * @param source 缓存原值
     * @param type 视图类型
     * @param <T> 目录项类型
     * @return 独立的视图对象，未命中时返回空值
     */
    private <T> T copy(T source, Class<T> type) {
        if (source == null) {
            return null;
        }
        T target = BeanUtils.instantiateClass(type);
        BeanUtils.copyProperties(source, target);
        return target;
    }
}
