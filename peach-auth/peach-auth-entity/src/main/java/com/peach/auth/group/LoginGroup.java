package com.peach.auth.group;

import com.peach.common.PeachGroup;

/**
 * 登录校验分组。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/21 20:41
 */
public class LoginGroup extends PeachGroup {

    /**
     * 标识登录请求需要执行的校验约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/21 21:58
     */
    public interface Login{}

    /**
     * 保留历史注册请求的校验分组。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/21 21:58
     */
    public interface Register{}
}
