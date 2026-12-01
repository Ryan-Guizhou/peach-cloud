package com.peach.common.util.language;

import cn.hutool.setting.dialect.Props;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.peach.common.util.StringUtil;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * 按语言、用途和国家加载文案资源，并缓存解析结果供响应与异常提示复用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/13 12:44
 */
public final class MultiLanguage {

    /**
     * 未指定语言时使用的语言代码。
     */
    static final String DEFAULT_LANGUAGE = "zh";

    /**
     * 通用文案资源包路径。
     */
    static final String DEFAULT_COMMON_PATH = "i18n.common";

    /**
     * 响应文案资源包路径。
     */
    static final String DEFAULT_RESPONE_PATH = "i18n.response";

    /**
     * 异常文案资源包路径。
     */
    static final String DEFAULT_EXCEPTION_PATH = "i18n.exception";

    /**
     * 语言资源文件名模板，依次是语言、用途和国家。
     */
    public static final String FILE_PATH = "{0}_{1}_{2}.properties";

    /**
     * 语言资源缓存，写入后 10 分钟过期。
     */
    private static final Cache<String, Props> CAFFINE_CACHE = Caffeine.newBuilder().expireAfterWrite(10, TimeUnit.MINUTES).build();

    private MultiLanguage() {
        throw new IllegalStateException("Utility class");
    }

    public static String getResponseMultiLanguage(String keyword, String language) {
        return getMultiLanguage(keyword, language, DEFAULT_RESPONE_PATH);
    }

    @Deprecated
    public static String getExceptionMultiLanguage(String keyword) {
        return getMultiLanguage(keyword,DEFAULT_LANGUAGE,DEFAULT_EXCEPTION_PATH);
    }

    public static String getExceptionMultiLanguage(String keyword, String language) {
        return getMultiLanguage(keyword, language, DEFAULT_EXCEPTION_PATH);
    }

    @Deprecated
    public static String getResponseMultiLanguage(String keyword) {
        return getMultiLanguage(keyword,DEFAULT_LANGUAGE,DEFAULT_RESPONE_PATH);
    }

    public static String getCommonMultiLanguage(String keyword,String language) {
        return getMultiLanguage(keyword,language,DEFAULT_COMMON_PATH);
    }

    @Deprecated
    public static String getCommonMultiLanguage(String keyword) {
        return getMultiLanguage(keyword,DEFAULT_LANGUAGE,DEFAULT_COMMON_PATH);
    }


    /**
     * 获取多语言
     * @param keyword 关键字
     * @param language 语言
     * @param useType 使用类型
     * @return 多语言
     */
    public static String getMultiLanguage(String keyword, String language, String useType) {
        String country = Locale.SIMPLIFIED_CHINESE.getCountry();
        if (Locale.US.getLanguage().equals(language)) {
            country = Locale.US.getCountry();
        } else if (Locale.KOREA.getLanguage().equals(language)) {
            country = Locale.KOREA.getCountry();
        }

        String fileName = MessageFormat.format(FILE_PATH, useType.replace(".", "/"), language, country);
        String cacheKey = useType.replace("i18n", "") + "_" + language + "_" + country;
        Props props = CAFFINE_CACHE.get(cacheKey, key -> new Props(fileName, StandardCharsets.UTF_8));
        Object o = props.get(keyword);
        if (o == null) {
            return null;
        }
        return StringUtil.getStringValue(o);
    }

}
