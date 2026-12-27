package com.peach.fileservice.service.support;

import com.peach.fileservice.vo.CloudStorageInstanceVO;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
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

    /** 存储实例目录缓存名。 */
    public static final String CACHE = "peach-file-storage-instance";
    /** 写事务内绕过共享缓存的条件表达式。 */
    private static final String ENABLED = "#root.target.cacheAllowed()";

    /**
     * 按机构与实例标识读取脱敏视图。
     *
     * @param orgId 当前机构
     * @param instanceId 实例标识
     * @param loader 回源查询
     * @return 脱敏实例，不存在时返回 null
     */
    @Cacheable(cacheNames = CACHE, key = "'id:' + #p0 + ':' + #p1", condition = ENABLED, unless = "#result == null")
    public CloudStorageInstanceVO read(String orgId, String instanceId, Supplier<CloudStorageInstanceVO> loader) {
        return copy(loader.get());
    }

    /**
     * 按机构缓存已启用实例列表，空列表不缓存。
     *
     * @param orgId 当前机构
     * @param loader 回源查询
     * @return 脱敏实例列表
     */
    @Cacheable(cacheNames = CACHE, key = "'enabled:' + #p0", condition = ENABLED,
            unless = "#result == null || #result.isEmpty()")
    public List<CloudStorageInstanceVO> readEnabled(String orgId, Supplier<List<CloudStorageInstanceVO>> loader) {
        List<CloudStorageInstanceVO> result = loader.get();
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
     * 提交后失效当前机构的实例详情和启用列表。
     *
     * @param orgId 当前机构
     * @param instanceId 实例标识
     */
    @Caching(evict = {
            @CacheEvict(cacheNames = CACHE, key = "'id:' + #p0 + ':' + #p1"),
            @CacheEvict(cacheNames = CACHE, key = "'enabled:' + #p0")
    })
    public void evict(String orgId, String instanceId) {
        // 注解负责删除缓存条目。
    }

    /**
     * 在事务提交后失效缓存；无事务时立即失效。
     *
     * @param cache 缓存组件，必须通过 Spring 代理调用
     * @param orgId 当前机构
     * @param instanceId 实例标识
     */
    public static void evictAfterCommit(StorageInstanceCache cache, String orgId, String instanceId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cache.evict(orgId, instanceId);
                }
            });
            return;
        }
        cache.evict(orgId, instanceId);
    }

    /**
     * 复制脱敏视图，避免调用方改写缓存中的对象。
     *
     * @param source 已脱敏实例
     * @return 独立副本，源为空时返回 null
     */
    private static CloudStorageInstanceVO copy(CloudStorageInstanceVO source) {
        if (source == null) {
            return null;
        }
        CloudStorageInstanceVO copy = new CloudStorageInstanceVO();
        BeanUtils.copyProperties(source, copy);
        return copy;
    }
}
