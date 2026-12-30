package com.peach.auth.service.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.common.AuthLoginValueSetConst;
import com.peach.common.response.Response;
import com.peach.common.util.StringUtil;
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
 * 登录初始化展示参数缓存。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 15:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginInitConfigCache {

    /**
     * 只包含公开登录参数的可回源缓存。
     */
    public static final String CACHE = "login-config";

    private final SettingFeignClient settingFeignClient;
    private final ObjectMapper objectMapper;

    /** 仅缓存公开登录展示参数，实际验证码判断单独回源。 */
    @Cacheable(cacheNames = CACHE, key = "'options'", sync = true)
    public Map<String, String> load() {
        return loadFromSetting();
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
