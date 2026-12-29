package com.peach.auth.service.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.common.AuthLoginValueSetConst;
import com.peach.common.response.Response;
import com.peach.common.util.StringUtil;
import com.peach.redis.manager.ConcurrentCacheLoads;
import com.peach.setting.openfeign.SettingFeignClient;
import com.peach.setting.vo.ValueSetItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 按平台配置版本缓存登录初始化值集，配置发布后旧键自然失效。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 15:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginInitConfigCache {

    private final ConcurrentCacheLoads loads = new ConcurrentCacheLoads();
    /**
     * 只包含公开登录参数的可回源缓存。
     */
    public static final String CACHE = "peach-auth-login-config";

    private final ObjectMapper objectMapper;

    private final SettingFeignClient settingFeignClient;

    /**
     * 读取当前配置版本；setting 不可用时返回空，调用方改为直查并回退默认值。
     *
     * @return 当前配置版本，不可用时返回 null
     */
    public Long currentVersion() {
        try {
            Response response = settingFeignClient.version();
            if (response == null || !response.isSuccess() || response.getData() == null) {
                return null;
            }
            return objectMapper.convertValue(response.getData(), Long.class);
        } catch (RuntimeException exception) {
            log.warn("Load setting version failed, reason={}", exception.getClass().getSimpleName());
            return null;
        }
    }

    /**
     * 按配置版本缓存已成功加载的登录值集，失败结果不进入缓存。
     *
     * @param version 当前平台配置版本
     * @return 登录配置，加载失败时返回 null
     */
    @Cacheable(cacheNames = CACHE, key = "#p0", unless = "#result == null || #result.isEmpty()")
    public Map<String, String> load(long version) {
        Map<String, String> options = loads.load(Long.toString(version), this::loadFromSetting);
        return options == null ? null : new LinkedHashMap<>(options);
    }

    /**
     * 直接从 setting 读取登录值集，不经过缓存。
     *
     * @return 登录配置，加载失败时返回 null
     */
    public Map<String, String> loadFromSetting() {
        try {
            Response response = settingFeignClient.listValueSetItems(AuthLoginValueSetConst.VALUE_SET_CODE);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                log.warn("Failed to load login value set from setting service");
                return null;
            }
            List<ValueSetItemVO> items = objectMapper.convertValue(response.getData(), new TypeReference<>() {
            });
            if (CollectionUtils.isEmpty(items)) {
                return Map.of();
            }
            Map<String, String> values = new LinkedHashMap<>();
            for (ValueSetItemVO item : items) {
                if (item == null || StringUtil.isBlank(item.getItemCode()) || StringUtil.isBlank(item.getItemValue())) {
                    continue;
                }
                if (item.getStatus() != null && item.getStatus() == 0) {
                    continue;
                }
                values.put(StringUtil.trim(item.getItemCode()), StringUtil.trim(item.getItemValue()));
            }
            return values;
        } catch (RuntimeException exception) {
            log.warn("Load login value set failed, reason={}", exception.getClass().getSimpleName());
            return null;
        }
    }
}
