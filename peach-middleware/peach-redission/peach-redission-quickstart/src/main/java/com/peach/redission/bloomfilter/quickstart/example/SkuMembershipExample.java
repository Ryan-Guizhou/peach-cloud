package com.peach.redission.bloomfilter.quickstart.example;

import com.peach.redis.bloom.core.BloomFilterManager;
import com.peach.redis.bloom.core.BloomFilterOptions;
import com.peach.redis.bloom.core.BloomResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 商品 SKU 成员判断：初始化命名空间后写入单值，再判断存在 / 不存在。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SkuMembershipExample {

    /**
     * 隔离商品成员关系的命名空间。
     */
    public static final String NAMESPACE = "qs-sku-member";

    private final BloomFilterManager manager;

    /**
     * 清空并初始化命名空间（仅在段不存在时创建首段）。
     */
    public void resetAndInit() {
        manager.getFilter(NAMESPACE).clear();
        manager.<String>getFilter(NAMESPACE).rebuild(new BloomFilterOptions(1000L, 0.01d), sink -> { });
        log.info("sku membership init, namespace={}", NAMESPACE);
    }

    /**
     * 写入单个 SKU。
     *
     * @return true 表示该值此前可能不存在（近似语义）
     */
    public boolean add(String sku) {
        boolean added = manager.<String>getFilter(NAMESPACE).add(sku);
        log.info("sku membership add, sku={}, added={}", sku, added);
        return added;
    }

    /**
     * 判断 SKU 是否可能存在；命中仍需回查权威数据源。
     */
    public boolean mightContain(String sku) {
        boolean present = manager.<String>getFilter(NAMESPACE).check(sku) != BloomResult.DEFINITELY_NOT_EXIST;
        log.info("sku membership mightContain, sku={}, present={}", sku, present);
        return present;
    }

    /**
     * 清理本样例命名空间，供测试隔离。
     */
    public void clear() {
        manager.getFilter(NAMESPACE).clear();
    }
}
