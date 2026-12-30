package com.peach.setting.service.impl;

import com.alibaba.fastjson.JSON;
import com.peach.common.util.language.PublishedJsonCache;
import com.peach.common.util.language.TranslationSnapshot;
import com.peach.setting.vo.FrontendTranslationsVO;
import com.peach.setting.service.support.SettingVersionCache;
import lombok.RequiredArgsConstructor;
import com.peach.redis.tool.RedisDao;
import org.springframework.stereotype.Service;

/**
 * 提供前端启动和在线版本核对的只读视图。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:44
 */
@Service
@RequiredArgsConstructor
public class SettingRuntimeService {

    private final RedisDao redis;

    private final SettingVersionCache cache;

    private final PublishedJsonCache<TranslationSnapshot> snapshots = new PublishedJsonCache<>();

    /**
     * 从当前Redis发布快照提取前端资源，快照缺失时明确失败。
     *
     * @return 仅包含前端资源和版本信息的公共视图
     */
    public FrontendTranslationsVO frontend() {
        String json = (String) redis.vGet(TranslationSnapshot.REDIS_KEY);
        if (json == null) {
            throw new IllegalStateException("Translations have not been published");
        }
        TranslationSnapshot snapshot = snapshots.resolve(json, value -> JSON.parseObject(value, TranslationSnapshot.class));
        if (snapshot == null) {
            throw new IllegalStateException("Published translation snapshot is invalid");
        }
        FrontendTranslationsVO view = new FrontendTranslationsVO();
        view.setRevision(snapshot.getRevision());
        view.setDefaultLocale(snapshot.getDefaultLocale());
        view.setLocales(snapshot.getLocales());
        view.setResources(snapshot.getFrontend());
        return view;
    }
    public long version() {
        return cache.version();
    }
}
