package com.peach.setting.launch.initialize;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 声明启动时允许预热的平台目录编码，未提供清单时跳过对应任务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 11:00
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "peach.setting.cache-warmup", ignoreUnknownFields = false)
public class SettingCacheWarmupProperties {

    private List<String> dictionaryCodes = List.of();
    private List<String> valueSetCodes = List.of();
}
