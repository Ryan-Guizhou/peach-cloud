package com.peach.common;

/**
 * 新增和更新使用的校验分组；更新分组不会自动带上新增分组的约束。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public class PeachGroup {

    /**
     * 新增时才生效的约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    public interface InsertGroup {
    }

    /**
     * 更新时才生效的约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    public interface UpdateGroup {
    }

    /**
     * 删除时才生效的约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    public interface DeleteGroup {
    }

    /**
     * 查询时才生效的约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    public interface QueryGroup {
    }
}
