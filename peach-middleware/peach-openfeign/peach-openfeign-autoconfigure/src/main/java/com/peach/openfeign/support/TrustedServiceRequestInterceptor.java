package com.peach.openfeign.support;

import com.peach.common.constant.InternalEndpointPolicy;

import com.peach.common.security.ServiceRequestSignature;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;

import java.time.Instant;
import java.util.UUID;

/**
 * 只对明确内部动作签名，调用方和受众来自本地服务配置及 Feign 目标。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public class TrustedServiceRequestInterceptor implements RequestInterceptor, Ordered {

    private final Environment environment;

    public TrustedServiceRequestInterceptor(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void apply(RequestTemplate template) {
        if (!InternalEndpointPolicy.requiresServiceIdentity(template.path())) {
            return;
        }
        String caller = environment.getRequiredProperty("spring.application.name");
        String audience = template.feignTarget().name();
        String action = first(template, "X-Peach-Service-Action");
        String tenant = first(template, "X-Peach-Target-Tenant");
        String key = environment.getRequiredProperty("peach.internal-service.signing-key");
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String nonce = UUID.randomUUID().toString().replace("-", "");
        String signature = ServiceRequestSignature.sign(key, caller, audience, action, tenant,
                template.method(), template.url(), timestamp, nonce, template.body());
        replace(template, "Caller", caller);
        replace(template, "Audience", audience);
        replace(template, "Time", timestamp);
        replace(template, "Nonce", nonce);
        replace(template, "Signature", signature);
    }

    /**
     * 取得必须且唯一的内部调用请求头值。
     * @param template Feign 请求模板
     * @param name 请求头名称
     * @return 唯一请求头值
     */
    private String first(RequestTemplate template, String name) {
        var values = template.headers().get(name);
        if (values == null || values.size() != 1) {
            throw new IllegalStateException("Explicit internal action and tenant required");
        }
        return values.iterator().next();
    }

    /**
     * 替换指定服务签名请求头，避免旧值与新值并存。
     * @param template Feign 请求模板
     * @param field 服务请求头字段
     * @param value 替换值
     */
    private void replace(RequestTemplate template, String field, String value) {
        String name = "X-Peach-Service-" + field;
        template.removeHeader(name);
        template.header(name, value);
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
