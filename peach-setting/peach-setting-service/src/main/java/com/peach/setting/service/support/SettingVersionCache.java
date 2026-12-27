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
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:29
 */
@Component
@RequiredArgsConstructor
public class SettingVersionCache {
    public static final String CATALOG = "peach-setting-catalog";
    private static final String ENABLED = "#root.target.cacheAllowed()";

    private final SettingRevisionDao revisionDao;
    private final SettingRevisionPublisher publisher;

    /** 查询当前版本，不能以本地旧版本降级。 */
    public long version() {
        return revisionDao.selectVersion();
    }

    /** 缓存单条公共配置。显式指定键，避免把回源函数或查询原文放入缓存键。 */
    @Cacheable(cacheNames = CATALOG, cacheResolver = "settingCacheResolver", condition = ENABLED,
            key = "#root.target.key(#p0, 'object', #p2, #p1)", unless = "#result == null")
    public <T> T read(String namespace, String identity, Class<T> type, Supplier<T> loader) {
        return loader.get();
    }

    /** 保持跨节点反序列化的集合类型稳定，不缓存缺失或空列表。 */
    @Cacheable(cacheNames = CATALOG, cacheResolver = "settingCacheResolver", condition = ENABLED,
            key = "#root.target.key(#p0, 'list', #p2, #p1)", unless = "#result == null || #result.isEmpty()")
    public <T> List<T> readList(String namespace, String identity, Class<T> type, Supplier<List<T>> loader) {
        List<T> result = loader.get();
        return result == null ? null : new ArrayList<>(result);
    }

    /** 写事务直接查询数据库，防止未提交的数据被共享。 */
    public boolean cacheAllowed() {
        return !TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly();
    }

    /** 必须由业务事务调用，提交失败时版本一并回滚。 */
    public void changed() {
        revisionDao.increaseVersion();
        TransactionUtils.runAfterCommit(publisher::publish);
    }

    /**
     * 同时隔离查询形状和返回类型，业务编码与主键相同也不会共用缓存。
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
