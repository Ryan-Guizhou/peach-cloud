package com.peach.auth.openfeign.autoconfigure;

import com.peach.auth.openfeign.AuthFeignClient;
import com.peach.auth.openfeign.fallback.AuthFeignClientFallbackFactory;
import com.peach.openfeign.support.PeachFeignFallbackSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;

import jakarta.annotation.PostConstruct;


/**
 * 认证服务 Feign 的自动配置；业务声明同类型 Bean 后，默认降级工厂退出。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025-11-25 17:47
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass(FeignClient.class)
@EnableFeignClients(clients = AuthFeignClient.class)
public class PeachAuthFeignAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public AuthFeignClientFallbackFactory authFeignClientFallbackFactory(PeachFeignFallbackSupport fallbackSupport) {
        return new AuthFeignClientFallbackFactory(fallbackSupport);
    }

    @PostConstruct
    public void init() {
        log.info("Auth Feign client initialized");
    }
}
