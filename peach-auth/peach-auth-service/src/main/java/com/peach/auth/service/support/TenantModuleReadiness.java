package com.peach.auth.service.support;

import java.util.Set;

/**
 * 已开通模块的真实就绪检查，未知模块不能被当作已就绪。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public interface TenantModuleReadiness {
    /** 返回该检查器负责的已注册服务路径模块。 */
    Set<String> modules();

    /** 验证真实租户所需的模块配置，不就绪必须抛异常。 */
    void check(String tenantId);
}
