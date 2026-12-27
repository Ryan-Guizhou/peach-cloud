package com.peach.common.util.language;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
/**
 * 未收录的文案与缺失资源包都不能阻断异常消息本身。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 13:30
 */
class MultiLanguageTest {

    /**
     * 资源包中没有该键时返回 null，由调用方回退原始消息。
     */
    @Test
    void unknownKeywordResolvesToNull() {
        assertThat(MultiLanguage.load("no.such.key", "zh", MultiLanguage.DEFAULT_EXCEPTION_PATH)).isNull();
    }

    /**
     * 缓存基础设施不可用时静态入口仍返回结果，不影响异常输出。
     */
    @Test
    void staticEntrySurvivesMissingCacheInfrastructure() {
        assertThatCode(() -> MultiLanguage.getExceptionMultiLanguage("no.such.key", "zh")).doesNotThrowAnyException();
        assertThat(MultiLanguage.getExceptionMultiLanguage("no.such.key", "zh")).isNull();
    }

    /**
     * 已收录的键按语言返回对应文案。
     */
    @Test
    void knownKeywordReturnsLocalizedText() {
        assertThat(MultiLanguage.load("fail", "zh", MultiLanguage.DEFAULT_RESPONE_PATH)).isEqualTo("失败");
        assertThat(MultiLanguage.load("fail", "en", MultiLanguage.DEFAULT_RESPONE_PATH)).isNotBlank();
    }
}
