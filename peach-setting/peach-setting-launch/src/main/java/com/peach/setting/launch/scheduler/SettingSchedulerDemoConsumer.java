package com.peach.setting.launch.scheduler;

import com.peach.rocket.annotation.MqConsumer;
import com.peach.rocket.core.MqConsumeContext;
import com.peach.rocket.core.MqMessageHandler;
import com.peach.scheduler.core.PeachJobExecutor;
import com.peach.scheduler.transport.JobExecutionCommand;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * setting 服务执行命令入口，统一通过执行器完成 Claim 和结果上报，保留旧消费组名兼容消费位置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 22:00
 */
@Component
@ConditionalOnProperty(prefix = "peach.scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
@MqConsumer(topic = "scheduler-execute-peach-setting", tag = "execute",
        consumerGroup = "peach-setting-scheduler-demo-executor", idempotent = true)

public class SettingSchedulerDemoConsumer implements MqMessageHandler<JobExecutionCommand> {
    private final PeachJobExecutor executor;

    /**
     * 创建命令消费者。
     * @param executor 受管任务执行器
     */
    public SettingSchedulerDemoConsumer(PeachJobExecutor executor) {
        this.executor = executor;
    }

    @Override
    public void handle(JobExecutionCommand command, MqConsumeContext context) {
        // 经执行器租约与幂等校验后再调用任务Handler。
        executor.execute(command);
    }
}
