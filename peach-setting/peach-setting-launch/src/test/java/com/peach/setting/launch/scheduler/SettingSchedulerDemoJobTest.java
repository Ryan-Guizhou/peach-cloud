package com.peach.setting.launch.scheduler;

import com.peach.scheduler.core.JobRegistry;
import com.peach.scheduler.core.PeachJobExecutor;
import com.peach.scheduler.transport.JobExecutionCommand;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证测试 Handler 注册名称和无业务副作用的成功结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 22:00
 */
class SettingSchedulerDemoJobTest {

    /**
     * 验证示例任务完成注册和执行。
     */
    @Test
    void shouldRegisterAndExecuteDemo() {
        JobRegistry registry = new JobRegistry();
        registry.register(new SettingSchedulerDemoJob());
        assertThat(registry.getRequired("settingSchedulerDemo").execute(null).isSuccess()).isTrue();
        assertThat(registry.descriptors()).hasSize(1);
    }

    /**
     * 验证命令委托受管执行器。
     */
    @Test
    void shouldDelegateCommandsToManagedExecutor() {
        var executor = Mockito.mock(PeachJobExecutor.class);
        var command = new JobExecutionCommand(
                "test-execution", "test-job", "peach-setting", "settingSchedulerDemo", "{}", 30000, 1, "test-trace");
        new SettingSchedulerDemoConsumer(executor).handle(command, null);
        Mockito.verify(executor).execute(command);
    }

    /**
     * 验证仅开启示例后暴露对应处理器。
     */
    @Test
    void shouldOnlyExposeHandlerWhenDemoIsEnabled() {
        new ApplicationContextRunner()
                .withUserConfiguration(SettingSchedulerDemoJob.class)
                .run(context -> assertThat(context).doesNotHaveBean(SettingSchedulerDemoJob.class));
        new ApplicationContextRunner()
                .withPropertyValues("peach.scheduler.demo.enabled=true")
                .withUserConfiguration(SettingSchedulerDemoJob.class)
                .run(context -> assertThat(context).hasSingleBean(SettingSchedulerDemoJob.class));
    }
}
