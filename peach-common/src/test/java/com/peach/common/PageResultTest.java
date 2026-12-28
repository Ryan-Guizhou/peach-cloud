package com.peach.common;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证分页结果中的数据列表与总记录数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class PageResultTest {

    /**
     * 核验分页列表及总条数。
     */
    @Test
    void shouldHoldPagedResultAndTotals() {
        PageResult<String> pageResult = new PageResult<>(List.of("a", "b"), 10L)
                .setTopTotal(2L);

        assertThat(pageResult.getResult()).containsExactly("a", "b");
        assertThat(pageResult.getTotal()).isEqualTo(10L);
        assertThat(pageResult.getTopTotal()).isEqualTo(2L);
    }

    /**
     * 验证按页码和容量切分列表。
     */
    @Test
    void shouldSlicePageListByIndexAndSize() {
        PageList<Integer> pageList = new PageList<Integer>()
                .setPageIndex(2)
                .setPageSize(2);

        assertThat(pageList.getPageList(List.of(1, 2, 3, 4, 5))).containsExactly(3, 4);
    }
}
