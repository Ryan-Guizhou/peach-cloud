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
 * <p>可用数据源与事务管理器同时存在时，才注册默认编码服务。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11
 */
class CodeAutoConfigurationStartupTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PeachCodeAutoConfiguration.class));

    @Test
    void shouldBackOffWithoutJdbcInsteadOfFailingApplicationContext() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(CodeGenerator.class);
        });
    }

    @Test
    void shouldProvideCodeGeneratorWhenJdbcAndTransactionsExist() {
        runner.withBean(JdbcTemplate.class, () -> new JdbcTemplate(mock(DataSource.class)))
                .withBean(PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(CodeGenerator.class);
                });
    }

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
