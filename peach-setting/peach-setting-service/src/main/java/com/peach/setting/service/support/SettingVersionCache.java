package com.peach.setting.service.support;

import com.peach.common.exception.BusinessException;
import com.peach.setting.dao.SettingRevisionDao;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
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
     * 共享缓存只允许在非写事务中使用。
     */
    private static final String ENABLED = "#root.target.cacheAllowed()";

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
     * 缓存单条公共配置。显式指定键，避免把回源函数或查询原文放入缓存键。
     */
    @Cacheable(cacheNames = CATALOG, cacheResolver = "settingCacheResolver", condition = ENABLED,
            key = "#root.target.key(#p0, 'object', #p2, #p1)", unless = "#result == null")
    public <T> T read(String namespace, String identity, Class<T> type, Supplier<T> loader) {
        return loader.get();
    }

    /**
     * 保持跨节点反序列化的集合类型稳定，不缓存缺失或空列表。
     */
    @Cacheable(cacheNames = CATALOG, cacheResolver = "settingCacheResolver", condition = ENABLED,
            key = "#root.target.key(#p0, 'list', #p2, #p1)", unless = "#result == null || #result.isEmpty()")
    public <T> List<T> readList(String namespace, String identity, Class<T> type, Supplier<List<T>> loader) {
        List<T> result = loader.get();
        return result == null ? null : new ArrayList<>(result);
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
}
