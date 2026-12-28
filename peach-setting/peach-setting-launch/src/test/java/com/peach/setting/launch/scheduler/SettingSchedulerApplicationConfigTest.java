package com.peach.setting.launch.scheduler;

import com.peach.scheduler.PeachJobExecutorAutoConfiguration;
import com.peach.scheduler.PeachSchedulerAutoConfiguration;
import com.peach.scheduler.core.JobRegistry;
import com.peach.scheduler.core.PeachJobExecutor;
import com.peach.scheduler.transport.ExecutionLeaseClient;
import com.peach.scheduler.transport.ExecutionResultReporter;
import com.peach.virtualthread.autoconfigure.PeachVirtualThreadAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 验证主应用配置可直接装配测试任务和命令消费者，不依赖额外 profile。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 23:00
 */
class SettingSchedulerApplicationConfigTest {

    /**
     * 验证应用配置注册调度处理器与消费者。
     */
    @Test
    void applicationYamlShouldRegisterHandlerAndConsumer() throws Exception {
        var sources = new YamlPropertySourceLoader().load("main-application", new ClassPathResource("application.yml"));
        Path root = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(root.resolve("deploy/nacos/config"))) {
            root = root.getParent();
        }
        var loader = new YamlPropertySourceLoader();
        sources = new ArrayList<>(sources);
        sources.addAll(loader.load("shared-runtime", new FileSystemResource(
                root.resolve("deploy/nacos/config/peach-scheduler-executor.yml"))));
        sources.addAll(loader.load("service-runtime", new FileSystemResource(
                root.resolve("deploy/nacos/config/peach-setting.yml"))));
        final var runtimeSources = sources;
        new ApplicationContextRunner()
                .withPropertyValues("spring.application.name=peach-setting")
                .withConfiguration(AutoConfigurations.of(PeachVirtualThreadAutoConfiguration.class, PeachSchedulerAutoConfiguration.class, PeachJobExecutorAutoConfiguration.class))
                .withUserConfiguration(SettingSchedulerDemoJob.class, SettingSchedulerDemoConsumer.class)
                .withBean(ExecutionLeaseClient.class, () -> mock(ExecutionLeaseClient.class))
                .withBean(ExecutionResultReporter.class, () -> mock(ExecutionResultReporter.class))
                .withInitializer(context -> runtimeSources.forEach(source -> context.getEnvironment().getPropertySources().addLast(source)))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(PeachJobExecutor.class);
                    assertThat(context).hasSingleBean(SettingSchedulerDemoJob.class);
                    assertThat(context).hasSingleBean(SettingSchedulerDemoConsumer.class);
                    assertThat(context.getBean(JobRegistry.class).getRequired("settingSchedulerDemo")).isNotNull();
                    var environment = context.getEnvironment();
                    assertThat(environment.getProperty("peach.scheduler.enabled", Boolean.class)).isTrue();
                    assertThat(environment.getProperty("peach.scheduler.executor.application-name")).isEqualTo("peach-setting");
                    assertThat(environment.getProperty("peach.rocket.outbox.enabled", Boolean.class)).isTrue();
                    assertThat(environment.getProperty("peach.openfeign.same-token-enabled", Boolean.class)).isTrue();
                    assertThat(environment.getProperty("rocketmq.producer.group")).isEqualTo("peach-setting-scheduler-producer");
                });
    }
}
