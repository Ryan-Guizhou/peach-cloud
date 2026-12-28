package com.peach.scheduler.rocket;


import com.peach.rocket.outbox.MqOutboxPublisher;
import com.peach.scheduler.transport.ExecutionResultReporter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * 调度执行链路的消息传输装配，注册基于 RocketMQ 的命令与结果通道。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@AutoConfiguration(afterName = "com.peach.rocket.autoconfigure.PeachRocketOutboxAutoConfigure")
public class PeachSchedulerRocketAutoConfiguration {

    /**
     * 创建实例。
     *
     * @param outboxPublisher outbox Publisher。
     * @return 执行结果。
     */
    @Bean
    @ConditionalOnBean(MqOutboxPublisher.class)
    @ConditionalOnMissingBean(ExecutionResultReporter.class)
    public ExecutionResultReporter schedulerExecutionResultReporter(MqOutboxPublisher outboxPublisher) {
        return new RocketExecutionResultReporter(outboxPublisher);
    }
}
