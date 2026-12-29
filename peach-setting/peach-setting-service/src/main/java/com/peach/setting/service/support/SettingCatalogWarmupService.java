package com.peach.setting.service.support;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dao.DictItemDao;
import com.peach.setting.dao.ValueSetItemDao;
import com.peach.setting.service.IValueSetService;
import com.peach.setting.vo.DictItemVO;
import com.peach.setting.vo.ValueSetItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 复用目录缓存代理，在回源时限制条数，拒绝把不完整的列表写入正式缓存。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 11:00
 */
@Service
@RequiredArgsConstructor
@Validated
public class SettingCatalogWarmupService {

    /**
     * 每个编码允许预热的最大条数。
     */
    private static final int MAX_ITEMS = 500;

    private final SettingVersionCache cache;

    private final DictItemDao dictionaries;

    private final ValueSetItemDao valueSets;

    private final IValueSetService loginOptions;

    /**
     * 登录配置始终由业务入口聚合，避免绕过公开字段筛选。
     */
    public void warmLoginOptions() {
        loginOptions.itemListByValueSetCode(IValueSetService.LOGIN_CONFIG_CODE);
        requireHit(SettingVersionCache.LOGIN_OPTIONS, IValueSetService.LOGIN_CONFIG_CODE, ValueSetItemVO.class);
    }

    /**
     * 预热启用的平台字典，空结果或超限时终止当前编码的加载。
     *
     * @param code 字典编码
     */
    public void warmDictionary(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String code) {
        cache.readList(SettingVersionCache.DICT_ITEMS, code, DictItemVO.class,
                () -> complete(dictionaries.selectWarmupItems(code, MAX_ITEMS + 1)));
        requireHit(SettingVersionCache.DICT_ITEMS, code, DictItemVO.class);
    }

    /**
     * 只处理普通值集，登录页使用独立的公开参数查询。
     *
     * @param code 值集编码
     */
    public void warmValueSet(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String code) {
        if (IValueSetService.LOGIN_CONFIG_CODE.equals(code)) {
            throw new IllegalArgumentException("Login options require the public configuration loader");
        }
        cache.readList(SettingVersionCache.VALUE_SET_ITEMS, code, ValueSetItemVO.class,
                () -> complete(valueSets.selectWarmupItems(code, MAX_ITEMS + 1)));
        requireHit(SettingVersionCache.VALUE_SET_ITEMS, code, ValueSetItemVO.class);
    }

    /**
     * 正常查询允许缓存故障时回源，预热复查使用相同代理并拒绝再次回源。
     *
     * @param namespace 业务命名空间
     * @param code 目录编码
     * @param type 缓存条目类型
     * @param <T> 目录视图类型
     * @throws IllegalStateException 当前版本没有命中有效缓存
     */
    private <T> void requireHit(String namespace, String code, Class<T> type) {
        List<T> items = cache.readList(namespace, code, type, () -> {
            throw new IllegalStateException("Catalog cache miss after warmup");
        });
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("Catalog cache is empty after warmup");
        }
    }

    /**
     * 在缓存代理写入前检查回源结果。
     *
     * @param items 含额外探测行的候选数据
     * @param <T> 平台目录条目类型
     * @return 完整的非空列表
     * @throws IllegalStateException 无有效条目或数据量超过预热上限
     */
    private <T> List<T> complete(List<T> items) {
        if (items == null || items.isEmpty() || items.size() > MAX_ITEMS) {
            throw new IllegalStateException("Catalog warmup result is empty or exceeds the limit");
        }
        return items;
    }
}
