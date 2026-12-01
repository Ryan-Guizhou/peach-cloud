package com.peach.common.unique.impl;

import com.peach.common.unique.UniqueGenerator;
import com.peach.common.unique.UniqueGeneratorConst;

import java.util.UUID;

/**
 * 32 位无短横线 UUID 生成器实现。基于 UUID#randomUUID() 生成标准 UUID 并移除 "-" 分隔符，输出 32
 * 字符的纯十六进制小写字符串。作为历史存量逻辑的无缝兼容实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/8 16:15
 */
public class UuidUniqueGenerator implements UniqueGenerator {

    /**
     * UUID 字符串中的短横线。
     */
    private static final String SEPARATOR = "-";

    /**
     * 去掉短横线时替换成的空串。
     */
    private static final String EMPTY = "";

    @Override
    public String nextId() {
        return UUID.randomUUID().toString().replace(SEPARATOR, EMPTY);
    }

    @Override
    public String type() {
        return UniqueGeneratorConst.UUID;
    }
}
