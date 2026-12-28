package com.peach.setting.common.enums;

/**
 * 公告分组校验接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:20
 */
public interface NoticeGroup {

    /**
     * 标识 Notice新增时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface InsertGroup {}

    /**
     * 标识 Notice删除时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface DeleteGroup {}

    /**
     * 标识 Notice更新时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface UpdatetGroup {}

    /**
     * 标识 Notice发布时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface PublishGroup {}
}
