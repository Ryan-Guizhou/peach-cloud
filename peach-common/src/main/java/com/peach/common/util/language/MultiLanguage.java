package com.peach.common.util.language;

import cn.hutool.setting.dialect.Props;
import com.peach.common.SpringContextHolder;
import com.peach.common.util.StringUtil;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;

/**
 * 按语言、用途和国家加载文案资源，并缓存解析结果供响应与异常提示复用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/13 12:44
 */
@Component
public class MultiLanguage {
    /**
     * 未指定语言时使用的语言代码。
     */
    public static final String DEFAULT_LANGUAGE = "zh";

    /**
     * 通用文案资源包路径。
     */
    public static final String DEFAULT_COMMON_PATH = "i18n.common";

    /**
     * 响应文案资源包路径。
     */
    public static final String DEFAULT_RESPONE_PATH = "i18n.response";

    /**
     * 异常文案资源包路径。
     */
    public static final String DEFAULT_EXCEPTION_PATH = "i18n.exception";

    /**
     * 语言资源文件名模板，依次是语言、用途和国家。
     */
    public static final String FILE_PATH = "{0}_{1}_{2}.properties";

    public static String getResponseMultiLanguage(String keyword, String language) {
        return resolve(keyword, language, DEFAULT_RESPONE_PATH);
    }

    public static String getExceptionMultiLanguage(String keyword, String language) {
        return resolve(keyword, language, DEFAULT_EXCEPTION_PATH);
    }

    public static String getCommonMultiLanguage(String keyword, String language) {
        return resolve(keyword, language, DEFAULT_COMMON_PATH);
    }

    /**
     * 优先走注解缓存；未开启缓存的进程回退为直接读取，避免缓存基础设施阻断异常消息。
     * @param keyword 关键字
     * @param language 语言
     * @param useType 使用类型
     * @return 文案内容，未收录时返回 null
     */
    private static String resolve(String keyword, String language, String useType) {
        MultiLanguage instance = beanOrNull();
        if (instance == null) {
            return load(keyword, language, useType);
        }
        try {
            return instance.cached(keyword, language, useType);
        } catch (RuntimeException exception) {
            return load(keyword, language, useType);
        }
    }

    /**
     * 容器或组件不可用时返回 null，不触发容器错误日志。
     * @return 多语言组件，缺失时返回 null
     */
    private static MultiLanguage beanOrNull() {
        try {
            return SpringContextHolder.getBeansOfType(MultiLanguage.class).values().stream().findFirst().orElse(null);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /**
     * 缓存入口，按语言、用途和关键字缓存解析结果。
     * @param keyword 关键字
     * @param language 语言
     * @param useType 使用类型
     * @return 文案内容
     */
    @Cacheable(cacheNames = "peach-i18n-text", key = "#p2 + ':' + #p1 + ':' + #p0")
    public String cached(String keyword, String language, String useType) {
        return load(keyword, language, useType);
    }

    /**
     * 直接读取语言资源，不经过缓存层。
     * @param keyword 关键字
     * @param language 语言
     * @param useType 使用类型
     * @return 文案内容
     */
    public static String load(String keyword, String language, String useType) {
        String country = Locale.SIMPLIFIED_CHINESE.getCountry();
        if (Locale.US.getLanguage().equals(language)) {
            country = Locale.US.getCountry();
        } else if (Locale.KOREA.getLanguage().equals(language)) {
            country = Locale.KOREA.getCountry();
        }

        String fileName = MessageFormat.format(FILE_PATH, useType.replace(".", "/"), language, country);
        Props props = new Props(fileName, StandardCharsets.UTF_8);
        Object value = props.get(keyword);
        return value == null ? null : StringUtil.getStringValue(value);
    }
}
