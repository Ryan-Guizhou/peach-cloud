package com.peach.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 管理列表的分页参数。省略时沿用实体默认值，显式传空或超出范围时拒绝查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/26 18:30
 */
public abstract class PageQuery extends PeachEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @Override
    @NotNull(message = "validation.page.number")
    @Min(value = 1, message = "validation.page.number")
    public Integer getPageNum() {
        return super.getPageNum();
    }

    @Override
    @NotNull(message = "validation.page.size")
    @Min(value = 1, message = "validation.page.size")
    @Max(value = 100, message = "validation.page.size")
    public Integer getPageSize() {
        return super.getPageSize();
    }
}
