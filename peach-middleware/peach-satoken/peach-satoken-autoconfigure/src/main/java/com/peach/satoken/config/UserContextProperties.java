package com.peach.satoken.config;

import com.peach.satoken.security.SatokenEndpointRule;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

/**
 * 用户上下文配置属性。
 * <p>该配置只作用于引入 `peach-satoken-starter` 的 Servlet 业务服务。
 * 公开端点会跳过未登录用户上下文恢复，同时也会被 Same-Token 拦截器放行。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Data
@ConfigurationProperties(prefix = "peach.satoken.user-context")
public class UserContextProperties {

    /**
     * 是否启用当前用户上下文恢复过滤器。
     */
    private boolean enabled = true;

    /**
     * 业务服务侧公开端点列表。
     *
     * <p>命中该列表的请求允许未登录访问，并跳过 Same-Token 校验。网关路径被
     * StripPrefix 后进入业务服务，因此这里应配置业务服务真实 Servlet 路径。</p>
     */
    private List<SatokenEndpointRule> publicEndpoints = Arrays.asList(
            SatokenEndpointRule.of("OPTIONS", "/**"),
            SatokenEndpointRule.of("POST", "/auth/login"),
            SatokenEndpointRule.of("POST", "/auth/selectContext"),
            SatokenEndpointRule.of("POST", "/auth/logout"),
            SatokenEndpointRule.of("POST", "/auth/register"),
            SatokenEndpointRule.of("POST", "/auth/forget"),
            SatokenEndpointRule.of("POST", "/auth/reset"),
            SatokenEndpointRule.of("POST", "/auth/getCaptcha"),
            SatokenEndpointRule.of("POST", "/auth/checkCaptcha"),
            SatokenEndpointRule.of("POST", "/auth/init"),
            SatokenEndpointRule.of("POST", "/auth/security/activation/start"),
            SatokenEndpointRule.of("POST", "/auth/security/activate"),
            SatokenEndpointRule.of("POST", "/auth/security/recovery/start"),
            SatokenEndpointRule.of("POST", "/auth/security/reset"),
            SatokenEndpointRule.of("GET", "/auth/rsa-public-key"),
            SatokenEndpointRule.of("GET", "/health"),
            SatokenEndpointRule.of("GET", "/actuator/health"),
            SatokenEndpointRule.of("GET", "/actuator/health/readiness"),
            SatokenEndpointRule.of("GET", "/actuator/health/liveness"),
            SatokenEndpointRule.of("GET", "/favicon.ico")
    );

}
