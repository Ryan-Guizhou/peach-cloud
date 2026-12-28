package com.peach.satoken.autoconfigure;

import com.peach.common.audit.AuditContext;
import com.peach.common.audit.AuditContextProvider;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证默认审计上下文与业务实现的装配优先级。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 19:00
 */
class PeachAuditAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PeachAuditAutoConfiguration.class));

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clear();
    }

    /**
     * 验证默认审计上下文可用。
     */
    @Test
    void registersDefaultAuditContextProvider() {
        UserContext userContext = new UserContext();
        userContext.setUserId("default-user");
        userContext.setOrgId("default-org");
        SecurityContextHolder.set(userContext);

        contextRunner.run(context -> {
            assertThat(AuditContext.currentUserId()).contains("default-user");
            assertThat(AuditContext.currentOrgId()).contains("default-org");
        });
    }

    /**
     * 验证自定义审计上下文优先。
     */
    @Test
    void registersCustomAuditContextProvider() {
        contextRunner
                .withBean(AuditContextProvider.class, CustomAuditContextProvider::new)
                .run(context -> assertThat(AuditContext.currentUserId()).contains("custom-user"));
    }

    /**
     * 覆盖默认审计上下文以验证业务自定义优先级。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    private static final class CustomAuditContextProvider implements AuditContextProvider {

        @Override
        public String currentUserId() {
            return "custom-user";
        }

        @Override
        public String currentOrgId() {
            return "custom-org";
        }
    }
}
