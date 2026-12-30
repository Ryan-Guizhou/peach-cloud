package com.peach.fileservice.service.support;

import com.peach.fileservice.vo.CloudStorageInstanceVO;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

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

    private final CacheManager caches;

    public StorageInstanceCache(CacheManager caches) {
        this.caches = caches;
    }

    public void changed(String orgId) {
        caches.getCache("storage:" + orgId).clear();
    }

    @Cacheable(cacheNames = "storage", cacheResolver = "storageCacheResolver", key = "'id:' + #p1", sync = true)
    public CloudStorageInstanceVO read(String orgId, String instanceId, Supplier<CloudStorageInstanceVO> loader) {
        return copy(loader.get());
    }

    @Cacheable(cacheNames = "storage", cacheResolver = "storageCacheResolver", key = "'enabled'", sync = true)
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
