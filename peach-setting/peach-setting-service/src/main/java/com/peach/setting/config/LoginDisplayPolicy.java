package com.peach.setting.config;

import com.peach.redis.spi.CachePolicyProvider;
import org.springframework.stereotype.Component;

/**
 * 设置服务仅允许清理认证服务的公开登录展示缓存。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Component
public final class LoginDisplayPolicy implements CachePolicyProvider {
    @Override
    public String application(String name, String current) {
        return "login-config".equals(name) ? "peach-auth" : current;
    }

    @Override
    public Policy resolve(String name, Policy defaults) {
        return defaults;
    }
}
