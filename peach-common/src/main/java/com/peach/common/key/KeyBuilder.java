package com.peach.common.key;

import com.peach.common.util.StringUtil;

import java.text.MessageFormat;
import java.util.Objects;

/**
 * 通用 Key 构建器。封装 key 原文和模板格式化逻辑，供多个模块统一生成最终 key；具体业务 key 定义由所属模块维护。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 0:00
 */
public final class KeyBuilder {

    private final String realKey;

    /**
     * 保存最终键，空白时抛出 IllegalArgumentException。
     *
     * @param realKey 最终键
     */
    private KeyBuilder(String realKey) {
        if (StringUtil.isBlank(realKey)) {
            throw new IllegalArgumentException("key must not be blank");
        }
        this.realKey = realKey;
    }

    public static KeyBuilder of(String key) {
        return new KeyBuilder(key);
    }

    /**
     * 使用 {@link MessageFormat} 模板创建构建结果。
     *
     * @param pattern key 模板
     * @param args 模板参数
     * @return key 构建结果
     * @throws IllegalArgumentException pattern 为空白或格式化结果为空白时抛出
     */
    public static KeyBuilder format(String pattern, Object... args) {
        if (StringUtil.isBlank(pattern)) {
            throw new IllegalArgumentException("pattern must not be blank");
        }
        return new KeyBuilder(MessageFormat.format(pattern, args));
    }

    public static KeyBuilder from(KeyTemplate template, Object... args) {
        Objects.requireNonNull(template, "template must not be null");
        return format(template.pattern(), args);
    }

    public String getRealKey() {
        return realKey;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof KeyBuilder that)) {
            return false;
        }
        return realKey.equals(that.realKey);
    }

    @Override
    public int hashCode() {
        return realKey.hashCode();
    }

    @Override
    public String toString() {
        return realKey;
    }
}
