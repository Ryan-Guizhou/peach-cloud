package com.peach.setting.service.support;

import com.peach.setting.dao.SettingPublicationDao;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 平台目录的视图隔离和写入依赖。目录失效与外部策略发布分别登记。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@lombok.extern.slf4j.Slf4j
@Component
@RequiredArgsConstructor
public class SettingCatalog {
    public static final String DICT_ITEMS = "dict";
    public static final String VALUE_SET_ITEMS = "value-set";

    private final SettingCatalogCache catalog;
    private final CacheManager caches;
    private final SettingPublicationDao publication;
    private final SettingSnapshotPublisher publisher;

    public <T> T read(String namespace, String identity, Class<T> type, Supplier<T> loader) {
        return copy(catalog.read(namespace, "item:" + type.getName() + ":" + identity, loader), type);
    }

    public <T> List<T> readList(String namespace, String identity, Class<T> type, Supplier<List<T>> loader) {
        boolean scoped = DICT_ITEMS.equals(namespace) || VALUE_SET_ITEMS.equals(namespace);
        String name = scoped ? namespace + ":" + identity : namespace;
        String key = "list:" + type.getName() + (scoped ? "" : ":" + identity);
        List<T> items = catalog.readList(name, key, loader);
        if (items == null) {
            return null;
        }
        List<T> copies = new ArrayList<>(items.size());
        items.forEach(item -> copies.add(copy(item, type)));
        return copies;
    }

    public void dictionaryChanged(String code) {
        clear(DICT_ITEMS + ":" + code, "dictTypeDao", "dictItemDao");
        schedule("NOTIFY");
    }

    public void valueSetChanged(String code) {
        clear(VALUE_SET_ITEMS + ":" + code, "valueSetDao", "valueSetItemDao");
        schedule("NOTIFY");
    }

    public void parametersChanged() {
        clear("quickCodeDao", "quickCode", "login-config");
        schedule("NOTIFY");
    }

    public void policyChanged() {
        clear("ipWhitelistDao", "quickCodeDao", "quickCode");
        schedule("POLICY");
    }

    public void translationsChanged() {
        clear("languageDao", "multiMessageDao");
        schedule("LANGUAGE");
    }

    private void schedule(String target) {
        publication.pending(target);
        if (org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()
                .stream().noneMatch(NotifySettings.class::isInstance)) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new NotifySettings());
        }
    }

    /**
     * 等本事务全部缓存失效回调完成后，仅发布一次最终配置。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 12:00
     */
    private final class NotifySettings implements org.springframework.transaction.support.TransactionSynchronization {
        @Override
        public void afterCommit() {
            try {
                publisher.publish();
            } catch (RuntimeException failure) {
                log.warn("Settings committed, publication pending, reason={}", failure.getClass().getSimpleName());
            }
        }
    }

    private void clear(String... names) {
        for (String name : names) {
            caches.getCache(name).clear();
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
