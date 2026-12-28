package com.peach.common.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证集合工具对输入集合的处理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class PeachCollectionUtilTest {

    /**
     * 验证集合与映射的判空规则。
     */
    @Test
    void shouldCheckCollectionAndMapEmptiness() {
        assertThat(PeachCollectionUtil.isEmpty((List<?>) null)).isTrue();
        assertThat(PeachCollectionUtil.isEmpty(List.of())).isTrue();
        assertThat(PeachCollectionUtil.isNotEmpty(List.of("x"))).isTrue();

        assertThat(PeachCollectionUtil.isEmpty((Map<?, ?>) null)).isTrue();
        assertThat(PeachCollectionUtil.isEmpty(Map.of())).isTrue();
        assertThat(PeachCollectionUtil.isNotEmpty(Map.of("k", "v"))).isTrue();
    }

    @Test
    void shouldCollectAllNonEmptyLists() {
        assertThat(PeachCollectionUtil.collectAll(List.of("a"), List.of(), List.of("b", "c")))
                .containsExactly("a", "b", "c");
    }

    @Test
    void shouldPartitionList() {
        assertThat(PeachCollectionUtil.partition(List.of(1, 2, 3), 2))
                .containsExactly(List.of(1, 2), List.of(3));
    }
}
