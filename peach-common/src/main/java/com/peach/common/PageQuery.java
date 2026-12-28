package com.peach.common;

import com.peach.common.constant.ValidationMessageKey;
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
    @NotNull(message = ValidationMessageKey.PAGE_NUMBER)
    @Min(value = 1, message = ValidationMessageKey.PAGE_NUMBER)
    public Integer getPageNum() {
        return super.getPageNum();
    }

    @Override
    @NotNull(message = ValidationMessageKey.PAGE_SIZE)
    @Min(value = 1, message = ValidationMessageKey.PAGE_SIZE)
    @Max(value = 100, message = ValidationMessageKey.PAGE_SIZE)
    public Integer getPageSize() {
        return super.getPageSize();
    }
}
