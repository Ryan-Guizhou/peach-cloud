package com.peach.setting.common.enums;

/**
 * 值集项分组校验接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 22:08
 */
public interface ValueSetItemGroup {

    /**
     * 标识 ValueSetItem新增时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface InsertGroup {}

    /**
     * 标识 ValueSetItem删除时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface DeleteGroup {}

    /**
     * 标识 ValueSetItem更新时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface UpdatetGroup {}
}
