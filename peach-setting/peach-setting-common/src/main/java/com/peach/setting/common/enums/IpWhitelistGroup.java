package com.peach.setting.common.enums;

/**
 * IpWhitelist校验分组。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
public interface IpWhitelistGroup {

    /**
     * 标识 IpWhitelist新增时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface InsertGroup {}

    /**
     * 标识 IpWhitelist删除时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface DeleteGroup {}

    /**
     * 标识 IpWhitelist更新时生效的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    interface UpdatetGroup {}
}
