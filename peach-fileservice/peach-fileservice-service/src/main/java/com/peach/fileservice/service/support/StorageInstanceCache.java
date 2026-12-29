package com.peach.fileservice.service.support;

import com.peach.fileservice.vo.CloudStorageInstanceVO;
import com.peach.redis.manager.ConcurrentCacheLoads;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 缓存脱敏后的云存储实例目录，写事务内不回填未提交数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 15:00
 */
@Component
public class StorageInstanceCache {

    private final ConcurrentCacheLoads loads = new ConcurrentCacheLoads();

    /**
     * 存储实例目录缓存名。
     */
    public static final String CACHE = "peach-file-storage-instance";
    /**
     * 写事务内绕过共享缓存的条件表达式。
     */
    private static final String ENABLED = "#root.target.cacheAllowed()";

    /**
     * 按机构与实例标识读取脱敏视图。
     *
     * @param orgId 当前机构
     * @param instanceId 实例标识
     * @param version 写入事务提交后的机构目录版本
     * @param loader 回源查询
     * @return 脱敏实例，不存在时返回 null
     */
    @Cacheable(cacheNames = CACHE, key = "'id:' + #p0 + ':' + #p1 + ':' + #p2", condition = ENABLED, unless = "#result == null")
    public CloudStorageInstanceVO read(String orgId, String instanceId, long version, Supplier<CloudStorageInstanceVO> loader) {
        return copy(TransactionSynchronizationManager.isActualTransactionActive() ? loader.get()
                : loads.load("id:" + orgId + ":" + instanceId + ":" + version, loader));
    }

    /**
     * 按机构缓存已启用实例列表，空列表不缓存。
     *
     * @param orgId 当前机构
     * @param version 写入事务提交后的机构目录版本
     * @param loader 回源查询
     * @return 脱敏实例列表
     */
    @Cacheable(cacheNames = CACHE, key = "'enabled:' + #p0 + ':' + #p1", condition = ENABLED,
            unless = "#result == null || #result.isEmpty()")
    public List<CloudStorageInstanceVO> readEnabled(String orgId, long version, Supplier<List<CloudStorageInstanceVO>> loader) {
        List<CloudStorageInstanceVO> result = TransactionSynchronizationManager.isActualTransactionActive() ? loader.get()
                : loads.load("enabled:" + orgId + ":" + version, loader);
        if (result == null) {
            return null;
        }
        List<CloudStorageInstanceVO> copies = new ArrayList<>(result.size());
        for (CloudStorageInstanceVO item : result) {
            copies.add(copy(item));
        }
        return copies;
    }

    /**
     * 写事务内直接回源，避免把未提交实例放进共享缓存。
     *
     * @return 当前是否允许读写共享缓存
     */
    public boolean cacheAllowed() {
        return !TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly();
    }

    /**
     * 复制脱敏视图，避免调用方改写缓存中的对象。
     *
     * @param source 已脱敏实例
     * @return 独立副本，源为空时返回 null
     */
    public static CloudStorageInstanceVO copy(CloudStorageInstanceVO source) {
        if (source == null) {
            return null;
        }
        CloudStorageInstanceVO copy = new CloudStorageInstanceVO();
        BeanUtils.copyProperties(source, copy);
        return copy;
    }
}
