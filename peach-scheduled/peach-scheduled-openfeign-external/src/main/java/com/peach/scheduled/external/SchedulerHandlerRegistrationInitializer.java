package com.peach.scheduled.external;

import com.peach.common.response.Response;
import com.peach.scheduled.dto.HandlerRegistrationDTO;
import com.peach.scheduled.dto.SchedulerJobSaveDTO;
import com.peach.scheduler.config.PeachSchedulerProperties;
import com.peach.scheduler.core.JobDescriptor;
import com.peach.scheduler.core.JobRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.scheduling.annotation.Scheduled;

import java.net.InetAddress;

/**
 * 调度处理器Registration初始化器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public class SchedulerHandlerRegistrationInitializer implements SmartInitializingSingleton {
    private static final Logger log = LoggerFactory.getLogger(SchedulerHandlerRegistrationInitializer.class);
    private final JobRegistry registry;
    private final SchedulerHandlerExternalClient client;
    private final PeachSchedulerProperties properties;

    /**
     * 创建实例。
     *
     * @param registry 本地 Job Handler 注册表
     * @param client Scheduler 控制面 Feign Client
     * @param properties Scheduler 执行器配置
     */
    public SchedulerHandlerRegistrationInitializer(JobRegistry registry,
                                                   SchedulerHandlerExternalClient client,
                                                   PeachSchedulerProperties properties) {
        this.registry = registry;
        this.client = client;
        this.properties = properties;
    }

    @Override
    public void afterSingletonsInstantiated() {
        register();
    }

    /**
     * 调度模块说明。
     */
    @Scheduled(fixedDelayString = "${peach.scheduler.executor.handler-heartbeat-ms:60000}")
    public void heartbeat() {
        register();
    }

    /**
     * 向调度平台登记当前处理器。
     *
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void register() {
        HandlerRegistrationDTO request = new HandlerRegistrationDTO();
        request.setApplicationName(properties.getExecutor().getApplicationName());
        request.setInstanceId(resolveInstanceId());
        for (JobDescriptor descriptor : registry.descriptors()) {
            HandlerRegistrationDTO.Item item = new HandlerRegistrationDTO.Item();
            item.setHandlerName(descriptor.handlerName());
            item.setDescription(descriptor.description());
            var definition = properties.getExecutor().getJobs().get(descriptor.handlerName());
            boolean hasCode = descriptor.jobCode() != null && !descriptor.jobCode().isBlank();
            boolean hasName = descriptor.jobName() != null && !descriptor.jobName().isBlank();
            if (hasCode != hasName || (hasCode && definition == null)) {
                throw new IllegalStateException("Declared task requires jobCode, jobName and a configured registration definition");
            }
            if (definition != null && descriptor.jobCode() != null && !descriptor.jobCode().isBlank()
                    && descriptor.jobName() != null && !descriptor.jobName().isBlank()) {
                var task = new SchedulerJobSaveDTO();
                BeanUtils.copyProperties(definition, task);
                task.setJobCode(descriptor.jobCode());
                task.setJobName(descriptor.jobName());
                task.setApplicationName(request.getApplicationName());
                task.setHandlerName(descriptor.handlerName());
                task.setDescription(descriptor.description());
                item.setTask(task);
            }
            request.getHandlers().add(item);
        }
        if (request.getHandlers().isEmpty()) {
            log.info("Scheduler handler registration skipped because no handlers are registered, applicationName={}",
                    request.getApplicationName());
            return;
        }
        if (request.getApplicationName() == null || request.getApplicationName().isBlank()) {
            log.warn("Scheduler handler registration skipped because applicationName is blank");
            return;
        }
        try {
            Response response = SchedulerInternalCall.invoke(() -> client.register(request));
            if (response == null || response.getCode() == null || !response.isSuccess()) {
                log.warn("Scheduler handler registration was not acknowledged, applicationName={}, handlerCount={}",
                        request.getApplicationName(), request.getHandlers().size());
            }
        } catch (RuntimeException ex) {
            log.warn("Scheduler handler registration failed, applicationName={}, handlerCount={}, errorType={}",
                    request.getApplicationName(), request.getHandlers().size(), ex.getClass().getName());
        }
    }

    /**
     * 确定上报心跳的执行器标识。
     *
     * @return 执行器实例标识
     */
    private String resolveInstanceId() {
        String configured = properties.getExecutor().getInstanceId();
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        }
        catch (Exception ex) {
            return "unknown-instance";
        }
    }
}
