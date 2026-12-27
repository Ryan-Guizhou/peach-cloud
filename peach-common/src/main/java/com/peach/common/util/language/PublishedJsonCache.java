package com.peach.common.util.language;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * 按已发布 JSON 原文复用解析结果。内容变化后重新解析，解析失败不回退旧快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 15:00
 */
public final class PublishedJsonCache<T> {

    private final AtomicReference<Entry<T>> current = new AtomicReference<>();

    /**
     * 在 JSON 未变化时返回已解析对象，否则调用解析器并替换本地快照。
     *
     * @param json 当前 Redis 发布原文
     * @param parser 快照解析器
     * @return 解析后的快照，原文为空时返回 null
     */
    public T resolve(String json, Function<String, T> parser) {
        if (json == null) {
            return null;
        }
        Entry<T> cached = current.get();
        if (cached != null && json.equals(cached.json)) {
            return cached.value;
        }
        T parsed = parser.apply(json);
        if (parsed == null) {
            return null;
        }
        current.set(new Entry<>(json, parsed));
        return parsed;
    }

    /**
     * 已解析快照及其对应原文。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/27 15:00
     */
    private record Entry<T>(String json, T value) {
    }
}
