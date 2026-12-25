package com.peach.common.util.language;

import lombok.Data;
import java.util.Map;
import java.util.List;

/**
 * 已发布平台语言资源协议，前端接口必须裁剪后端资源。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:43
 */
@Data
public class TranslationSnapshot {
    /** 已发布语言资源快照的Redis键。 */
    public static final String REDIS_KEY = "peach:setting:translations:snapshot";
    private long revision;
    private String defaultLocale = "zh_CN";
    private List<String> locales = List.of("zh_CN", "en_US");
    private Map<String, Map<String, String>> frontend;
    private Map<String, Map<String, String>> backend;
}
