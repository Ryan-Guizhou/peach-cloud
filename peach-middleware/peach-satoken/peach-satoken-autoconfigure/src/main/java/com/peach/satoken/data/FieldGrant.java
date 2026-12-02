package com.peach.satoken.data;

import java.io.Serializable;

/**
 * 已通过能力上限验证的单路径字段许可。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
public record FieldGrant(String fieldCode, String viewMode, boolean editable, boolean delegable, String endTime)
        implements Serializable {

    /** 保留无期限字段策略的调用兼容性。 */
    public FieldGrant(String fieldCode, String viewMode, boolean editable, boolean delegable) {
        this(fieldCode, viewMode, editable, delegable, null);
    }
}
