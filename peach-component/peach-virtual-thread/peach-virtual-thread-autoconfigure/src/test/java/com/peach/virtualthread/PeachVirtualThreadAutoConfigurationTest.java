package com.peach.virtualthread;

import com.peach.virtualthread.annotation.VirtualGroup;
import com.peach.virtualthread.api.VirtualExecutorService;
import com.peach.virtualthread.autoconfigure.PeachVirtualThreadAutoConfiguration;
import com.peach.virtualthread.exception.VirtualTaskExceptionHandler;
import com.peach.virtualthread.registry.VirtualExecutorRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证执行器按组装配及业务覆盖行为。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:56
 */
class PeachVirtualThreadAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PeachVirtualThreadAutoConfiguration.class));

    /**
     * 验证每组独立注册一个执行器。
     */
    @Test
    void createsOneExecutorBeanPerConfiguredGroup() {
        contextRunner
                .withPropertyValues(
                        "peach.virtual-thread.groups.database.max-concurrency=12",
                        "peach.virtual-thread.groups.database.max-pending=24",
                        "peach.virtual-thread.groups.storage.max-concurrency=4",
                        "peach.virtual-thread.groups.storage.max-pending=8",
                        "peach.virtual-thread.groups.storage.backpressure=REJECT"
                )
                .run(context -> {
                    assertThat(context).hasBean("databaseVirtualExecutor");
                    assertThat(context).hasBean("storageVirtualExecutor");
                    assertThat(context).doesNotHaveBean("defaultVirtualExecutor");
                    assertThat(context.getBean("databaseVirtualExecutor")).isInstanceOf(VirtualExecutorService.class);
                    assertThat(context.getBean(VirtualExecutorRegistry.class).groupNames())
                            .containsExactlyInAnyOrder("database", "storage");
                });
    }

    /**
     * 验证可通过组限定名注入执行器。
     */
    @Test
    void injectsExecutorByVirtualGroupQualifier() {
        contextRunner
                .withUserConfiguration(QualifierConfiguration.class)
                .withPropertyValues("peach.virtual-thread.groups.database.max-concurrency=3")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    GroupClient client = context.getBean(GroupClient.class);
                    assertThat(client.executor().groupName()).isEqualTo("database");
                });
    }

    /**
     * 验证完全关闭自动装配。
     */
    @Test
    void canDisableStarterCompletely() {
        contextRunner
                .withPropertyValues(
                        "peach.virtual-thread.enabled=false",
                        "peach.virtual-thread.groups.database.max-concurrency=3"
                )
                .run(context -> {
                    assertThat(context).doesNotHaveBean("databaseVirtualExecutor");
                    assertThat(context).doesNotHaveBean(VirtualExecutorRegistry.class);
                });
    }

    /**
     * 验证非法阻塞等待配置在启动时被拒绝。
     */
    @Test
    void failsFastForInvalidBlockTimeout() {
        contextRunner
                .withPropertyValues(
                        "peach.virtual-thread.groups.remote.backpressure=BLOCK",
                        "peach.virtual-thread.groups.remote.acquire-timeout=0ms"
                )
                .run(context -> assertThat(context).hasFailed());
    }

    /**
     * 验证支持业务异常处理器覆盖。
     */
    @Test
    void allowsBusinessToOverrideExceptionHandler() {
        contextRunner
                .withUserConfiguration(CustomHandlerConfiguration.class)
                .withPropertyValues("peach.virtual-thread.groups.database.max-concurrency=3")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(VirtualTaskExceptionHandler.class);
                    assertThat(context.getBean(VirtualTaskExceptionHandler.class))
                            .isSameAs(context.getBean("customVirtualTaskExceptionHandler"));
                });
    }

    /**
     * 通过限定名选择业务组执行器。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 18:56
     */
    @Configuration(proxyBeanMethods = false)
    static class QualifierConfiguration {
        @Bean
        GroupClient groupClient(@VirtualGroup("database") VirtualExecutorService executor) {
            return new GroupClient(executor);
        }
    }

    /**
     * 为自动装配测试提供自定义处理器。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 18:56
     */
    @Configuration(proxyBeanMethods = false)
    static class CustomHandlerConfiguration {
        @Bean
        VirtualTaskExceptionHandler customVirtualTaskExceptionHandler() {
            return (context, throwable) -> { };
        }
    }

    /**
     * 验证按业务组注入的执行器实例。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 18:56
     */
    record GroupClient(VirtualExecutorService executor) {
    }
}
