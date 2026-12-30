package com.peach.code.autoconfigure;

import com.peach.code.CodeGenerator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.context.annotation.Configuration;
import com.peach.redis.tool.RedisDao;

/**
 * 业务编码发号能力的自动装配。
 * 仅在引入 {@code JdbcTemplate}、启用 {@code peach.code} 且业务方没有自定义
 * {@link CodeGenerator} 时创建默认实现。发号必须使用 MySQL 事务管理器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@AutoConfiguration
@AutoConfigureAfter(name = {"org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration",
        "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration",
        "com.peach.redis.tool.autoconfigure.RedisDaoAutoConfiguration"})

@ConditionalOnClass({JdbcTemplate.class, CodeGenerator.class})
@ConditionalOnProperty(prefix = "peach.code", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(CodeProperties.class)
public class PeachCodeAutoConfiguration {

    /**
     * 创建默认 MySQL 唯一事实源编码生成器。
     *
     * @param jdbcTemplate 业务数据库 JDBC 模板
     * @param properties 编码生成器配置
     * @param coordinatorProvider 可选 Redis 协调器
     * @return 默认编码生成器
     */
    @Bean
    @ConditionalOnBean(JdbcTemplate.class)
    @ConditionalOnMissingBean(CodeGenerator.class)
    public CodeGenerator codeGenerator(JdbcTemplate jdbcTemplate, CodeProperties properties,
                                       ObjectProvider<CodeSequenceCoordinator> coordinatorProvider) {
        return new PeachCodeGenerator(jdbcTemplate, properties,
                new DataSourceTransactionManager(jdbcTemplate.getDataSource()), coordinatorProvider.getIfAvailable());
    }

    /**
     * Redis 类和模板都存在时才加载可选协调实现。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/23 10:45
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RedisDao.class)
    static class RedisCoordinationConfiguration {

        @Bean
        @ConditionalOnBean(RedisDao.class)
        @ConditionalOnProperty(prefix = "peach.code", name = "redis-enabled", havingValue = "true", matchIfMissing = true)
        CodeSequenceCoordinator codeSequenceCoordinator(RedisDao redis, CodeProperties properties) {
            return new RedisCodeSequenceCoordinator(redis, properties);
        }
    }
}
