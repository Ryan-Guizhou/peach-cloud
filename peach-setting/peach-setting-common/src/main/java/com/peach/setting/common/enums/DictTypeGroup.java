package com.peach.setting.common.enums;

/**
 * 字典类型分组校验接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:20
 */
public interface DictTypeGroup {

    /**
     * 标识 DictType新增时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface InsertGroup {}

    /**
     * 标识 DictType删除时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface DeleteGroup {}

    /**
     * 标识 DictType更新时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface UpdatetGroup {}
}
