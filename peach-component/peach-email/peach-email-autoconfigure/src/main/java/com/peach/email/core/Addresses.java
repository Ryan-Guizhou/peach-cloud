package com.peach.email.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 收件人地址的规范化工具。
 *
 * <p>SMTP 会忽略地址大小写差异，因此去重与判空统一按小写比较，但保留调用方原始写法用于展示。
 * 空值与空白条目直接丢弃，避免把无效地址交给 JavaMail 后抛出难以定位的地址解析异常。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
public final class Addresses {

    private Addresses() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 合并多个地址集合并去重，保持首次出现顺序。
     *
     * @param groups 地址集合，允许包含 {@code null} 与空白条目
     * @return 去重后的非空白地址
     */
    @SafeVarargs
    public static List<String> distinct(Collection<String>... groups) {
        List<String> merged = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        for (Collection<String> group : groups) {
            if (group == null) {
                continue;
            }
            for (String address : group) {
                if (address == null || address.isBlank()) {
                    continue;
                }
                String normalized = address.trim();
                if (seen.add(normalized.toLowerCase())) {
                    merged.add(normalized);
                }
            }
        }
        return merged;
    }

    /**
     * 判断地址集合是否为空。
     *
     * @param addresses 地址集合，允许为 {@code null}
     * @return 没有有效地址时返回 {@code true}
     */
    public static boolean isEmpty(Collection<String> addresses) {
        return addresses == null || addresses.stream().allMatch(a -> a == null || a.isBlank());
    }

    /**
     * 拆分逗号分隔的地址字符串，便于把配置项直接转为地址列表。
     *
     * @param raw 逗号分隔的地址，允许为 {@code null}
     * @return 去除空白后的地址列表；输入为空时返回空列表
     */
    public static List<String> split(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }
}
