package com.peach.auth.service.support;

import com.peach.common.exception.BusinessException;
import com.peach.common.response.Response;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;
import java.util.function.Function;

/**
 * 为真正开通的文件和消息模块注册远程配置检查。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = {FileTenantReadinessClient.class, MessageTenantReadinessClient.class})
public class TenantBusinessReadinessConfiguration {

    @Bean
    public TenantModuleReadiness fileReadiness(FileTenantReadinessClient client) {
        return new RemoteReadiness(Set.of("file", "fileservice"), id -> client.check("tenant.check", id, id));
    }

    @Bean
    public TenantModuleReadiness messageReadiness(MessageTenantReadinessClient client) {
        return new RemoteReadiness(Set.of("message"), id -> client.check("tenant.check", id, id));
    }

    /**
     * 声明式注册的真实远程检查，未知或空响应均拒绝。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 20:00
     */
    private record RemoteReadiness(Set<String> modules, Function<String, Response> check) implements TenantModuleReadiness {

        @Override
        public void check(String tenantId) {
            Response response = check.apply(tenantId);
            if (response == null || !response.isSuccess()) {
                throw new BusinessException("Enabled tenant module is not ready");
            }
        }
    }
}
