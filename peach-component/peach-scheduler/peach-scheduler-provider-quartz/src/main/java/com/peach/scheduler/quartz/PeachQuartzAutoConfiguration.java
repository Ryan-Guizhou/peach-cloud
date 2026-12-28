package com.peach.scheduler.quartz;


import com.peach.scheduler.provider.ScheduleTriggerHandler;
import com.peach.scheduler.provider.SchedulingProvider;
import org.quartz.Scheduler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * 基于 Quartz 的调度引擎装配，把平台调度定义映射到 Quartz 的触发器与任务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@AutoConfiguration
@EnableConfigurationProperties(PeachQuartzProperties.class)
public class PeachQuartzAutoConfiguration {

    /**
     * 注册相关能力。
     *
     * @param scheduler scheduler。
     * @param triggerHandler trigger Handler。
     * @return 执行结果。
     */
    @Bean
    @ConditionalOnBean(ScheduleTriggerHandler.class)
    public QuartzTriggerHandlerRegistrar quartzTriggerHandlerRegistrar(Scheduler scheduler, ScheduleTriggerHandler triggerHandler) {
        return new QuartzTriggerHandlerRegistrar(scheduler, triggerHandler);
    }

    /**
     * 创建实例。
     *
     * @param scheduler scheduler。
     * @param properties properties。
     * @return 执行结果。
     */
    @Bean
    @ConditionalOnMissingBean(name = "quartzSchedulingProvider")
    public SchedulingProvider quartzSchedulingProvider(Scheduler scheduler, PeachQuartzProperties properties) {
        return new QuartzSchedulingProvider(scheduler, properties);
    }
}
