package com.peach.auth.group;

import com.peach.common.PeachGroup;
import jakarta.validation.groups.Default;
/**
 * 租户管理。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
public final class TenantGroup extends PeachGroup {
    /**
     * 租户新增分组，同时校验通用新增约束和默认字段约束。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/30 18:00
     */
    public interface InsertGroup extends PeachGroup.InsertGroup, Default {
    }

    /**
     * 租户更新分组，同时校验通用更新约束和默认字段约束。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/30 18:00
     */
    public interface UpdateGroup extends PeachGroup.UpdateGroup, Default {
    }
}
