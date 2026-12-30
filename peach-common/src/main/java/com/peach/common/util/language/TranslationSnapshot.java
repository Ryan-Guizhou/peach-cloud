package com.peach.common.util.language;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.StatusEnum;
import lombok.Data;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 已发布平台语言资源协议，前端接口必须裁剪后端资源。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:43
 */
@Data
public class TranslationSnapshot {
    /**
     * 已发布语言资源快照的Redis键。
     */
    public static final String REDIS_KEY = "peach:setting:translations:snapshot";
    /** 识别登录锁定提示中的等待分钟数，保留动态参数。 */
    private static final Pattern LOCK_MINUTES = Pattern.compile(
            "The account is locked, try again in ([0-9]{1,19}) minute\\(s\\)");
    private String defaultLocale = "zh_CN";
    private List<String> locales = List.of("zh_CN", "en_US");
    private Map<String, String> languageNames;
    private Map<String, Map<String, String>> frontend;
    private Map<String, Map<String, String>> backend;

    /**
     * 在已发布的语言中匹配请求头，未命中时选用平台默认语言。
     *
     * @param requested 请求的语言
     * @return 已启用的语言代码
     */
    public String resolveLocale(String requested) {
        return resolveLocale(requested, locales, defaultLocale);
    }

    /**
     * 按请求权重匹配可用语言，兼容平台下划线编码和浏览器区域标签。
     *
     * @param requested 请求语言头
     * @param supported 当前资源可用的语言
     * @param fallback 无匹配项时的默认语言
     * @return 平台语言编码
     */
    public static String resolveLocale(String requested, List<String> supported, String fallback) {
        if (requested == null || requested.isBlank()) {
            return fallback;
        }
        List<Locale.LanguageRange> ranges;
        try {
            ranges = Locale.LanguageRange.parse(requested.replace('_', '-'));
        } catch (IllegalArgumentException invalidHeader) {
            return fallback;
        }
        for (var range : ranges) {
            if (range.getWeight() == 0 || "*".equals(range.getRange())) {
                return fallback;
            }
            String candidate = range.getRange().replace('-', '_');
            String language = candidate.split("_", 2)[0] + "_";
            String related = null;
            for (String item : supported) {
                if (item.equalsIgnoreCase(candidate)) {
                    return item;
                }
                if (related == null && item.regionMatches(true, 0, language, 0, language.length())) {
                    related = item;
                }
            }
            if (related != null) {
                return related;
            }
        }
        return fallback;
    }

    /**
     * 先匹配业务或校验消息，仅标准响应使用状态码文案，保留未经收录的具体提示。
     *
     * @param locale 已匹配的请求语言
     * @param code 业务响应码
     * @param message 原始安全提示或消息键
     * @return 翻译后的提示
     */
    public String translate(String locale, String code, String message) {
        Map<String, String> defaults = backend.getOrDefault(defaultLocale, Map.of());
        Map<String, String> texts = backend.getOrDefault(locale, defaults);
        if (message != null && !message.isBlank()) {
            String translated = texts.getOrDefault(message, defaults.get(message));
            if (translated != null) {
                return translated;
            }
            var lock = LOCK_MINUTES.matcher(message);
            if (lock.matches()) {
                String template = texts.getOrDefault("login.lock.minutes", defaults.get("login.lock.minutes"));
                return template == null ? message : template.replace("{0}", lock.group(1));
            }
            if (StatusEnum.PARAM_ERROR.getCode().equals(code)) {
                if (message.startsWith("Execution not found: ")) {
                    String key = "scheduler.execution.missing";
                    return texts.getOrDefault(key, defaults.getOrDefault(key, message));
                }
                if (message.startsWith("Scheduler job not found: ")) {
                    String key = "scheduler.job.missing";
                    return texts.getOrDefault(key, defaults.getOrDefault(key, message));
                }
                String parameter = translateParameter(message, texts, defaults);
                if (parameter != null) {
                    return parameter;
                }
            }
            for (StatusEnum status : StatusEnum.values()) {
                if (status.getCode().equals(code) && status.getMessage().equals(message)) {
                    String key = "response." + code;
                    return texts.getOrDefault(key, defaults.getOrDefault(key, message));
                }
            }
            return message;
        }
        String key = "response." + code;
        return texts.getOrDefault(key, defaults.getOrDefault(key, message));
    }
    /**
     * 兼容各服务现有的缺参和类型错误格式，只插入字段名，不传入请求值。
     *
     * @param message 原始校验消息
     * @param texts 请求语言资源
     * @param defaults 默认语言资源
     * @return 匹配后的提示，未匹配时返回空
     */
    private String translateParameter(String message, Map<String, String> texts, Map<String, String> defaults) {
        int separator = message.indexOf(' ');
        if (separator < 1) {
            return null;
        }
        String key = switch (message.substring(separator + 1)) {
            case "must not be blank", "参数不能为空" -> ValidationMessageKey.PARAMETER_REQUIRED;
            case "has an invalid type", "参数类型错误" -> ValidationMessageKey.PARAMETER_TYPE;
            default -> null;
        };
        if (key == null) {
            return null;
        }
        String template = texts.getOrDefault(key, defaults.get(key));
        return template == null ? null : template.replace("{0}", message.substring(0, separator));
    }

    /**
     * 按原始文案定位文档和审计标签。只在请求语言存在对应译文时替换。
     */
    public String presentation(String locale, String source) {
        if (source == null || source.isBlank() || backend == null) {
            return source;
        }
        String key = "presentation." + source.replace('，', ',');
        Map<String, String> texts = backend.getOrDefault(locale, Map.of());
        return texts.getOrDefault(key, source);
    }
}
