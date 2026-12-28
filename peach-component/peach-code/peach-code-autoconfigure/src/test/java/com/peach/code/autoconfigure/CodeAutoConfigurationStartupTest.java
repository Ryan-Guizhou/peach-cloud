package com.peach.code.autoconfigure;

import com.peach.code.CodeGenerator;
import com.peach.code.autoconfigure.PeachCodeAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;
import org.springframework.transaction.PlatformTransactionManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 验证纯 JDBC 编码 Starter 在无 Redis、无数据源时不会产生缺失 Bean 的启动异常。
 *
 * 可用数据源与事务管理器同时存在时，才注册默认编码服务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 00:00
 */
class CodeAutoConfigurationStartupTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PeachCodeAutoConfiguration.class));

    /**
     * 验证缺少 JDBC 时跳过编码装配。
     */
    @Test
    void shouldBackOffWithoutJdbcInsteadOfFailingApplicationContext() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(CodeGenerator.class);
        });
    }

    /**
     * 验证同时提供 JDBC 与事务组件时生成器可用。
     */
    @Test
    void shouldProvideCodeGeneratorWhenJdbcAndTransactionsExist() {
        runner.withBean(JdbcTemplate.class, () -> new JdbcTemplate(mock(DataSource.class)))
                .withBean(PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(CodeGenerator.class);
                });
    }

    /**
     * 验证 Redis 可选依赖缺失时仍可启动。
     */
    @Test
    void optionalRedisClassesMayBeAbsent() {
        runner.withClassLoader(new FilteredClassLoader("org.springframework.data.redis"))
                .withBean(JdbcTemplate.class, () -> new JdbcTemplate(mock(DataSource.class)))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(CodeGenerator.class);
                });
    }
}
