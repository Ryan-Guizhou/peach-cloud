package com.peach.auth.service.support;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import java.util.ArrayList;
import java.util.List;

/**
 * 登录审计可信代理配置；未配置信任关系时不采信转发IP，日志固定保留六个自然月。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Data
@Indexed
@Component
@Validated
@ConfigurationProperties(prefix = "peach.auth.login-audit")
public class LoginAuditProperties {
    private List<String> trustedProxies = new ArrayList<>();
}
