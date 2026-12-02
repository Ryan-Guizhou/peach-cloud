package com.peach.satoken.data;

/**
 * 按当前可信会话解析注册业务操作；远程适配器必须传播真实用户委派并失败关闭。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
public interface DataAuthorizationProvider {

    /**
     * 重新验证成员、角色、能力上限与时效后返回完整路径。
     * @param businessCode 已注册业务对象
     * @param operationCode 已注册操作
     * @return 不含敏感值的授权约束
     */
    DataAuthorization authorize(String businessCode, String operationCode);
}
