package com.peach.setting.service.impl;

import com.peach.setting.common.constant.BrandOptionCodes;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.setting.service.IBrandConfigService;
import com.peach.setting.vo.QuickCodeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 品牌配置读取实现。
 * 品牌参数允许匿名读取，因此不经过管理员身份校验；
 * 缺失的项返回空字符串，避免前端因单项未配置而整体失败。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 21:10
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BrandConfigServiceImpl implements IBrandConfigService {

    private final QuickCodeDao dao;

    @Override
    public Map<String, String> publicBrandOptions() {
        Map<String, String> values = new LinkedHashMap<>();
        BrandOptionCodes.ALL.forEach(code -> values.put(code, ""));
        for (QuickCodeVO option : dao.selectPublicOptions(BrandOptionCodes.ALL)) {
            if (option == null || option.getCode() == null) {
                continue;
            }
            String value = option.getValue() == null ? option.getDefaultValue() : option.getValue();
            values.put(option.getCode(), value == null ? "" : value);
        }
        if (values.values().stream().allMatch(String::isEmpty)) {
            log.warn("Brand configuration is not published yet, every value is empty");
        }
        return values;
    }
}
