package com.peach.auth.launch;

import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 按 Spring 属性路径读取隔离测试库，兼容点分键和嵌套 YAML。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 19:03
 */
final class DatabaseTestSettings {

    private DatabaseTestSettings() {
    }

    /**
     * 仅读取数据库连接所需的属性，缺失时不输出配置正文或凭证。
     */
    static Map<String, String> hikari(String yaml) {
        var factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ByteArrayResource(yaml.getBytes(StandardCharsets.UTF_8)));
        var properties = factory.getObject();
        if (properties == null) {
            throw new IllegalStateException("Missing test datasource settings");
        }
        String prefix = "spring.datasource.hikari.";
        String url = properties.getProperty(prefix + "jdbc-url");
        String username = properties.getProperty(prefix + "username");
        String password = properties.getProperty(prefix + "password");
        if (url == null || url.isBlank() || username == null || username.isBlank() || password == null) {
            throw new IllegalStateException("Incomplete test datasource settings");
        }
        return Map.of("jdbc-url", url, "username", username, "password", password);
    }
}
