package com.peach.auth.service.scheduler;

import com.peach.auth.service.impl.TenantInitializationService;
import com.peach.auth.vo.TenantInitTaskVO;
import com.peach.scheduler.annotation.PeachJob;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Component;

/**
 * 通过已有调度执行链扫描持久化租户初始化任务；任务状态不依赖调度消息顺序。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:00
 */
@Slf4j
@Indexed
@Component
@RequiredArgsConstructor
@PeachJob(value = "tenantInitialization", jobCode = "auth_tenant_initialization",
        jobName = "租户初始化", description = "处理已注册的租户初始化步骤")
public class TenantInitializationJob implements JobHandler {

    private final TenantInitializationService initializationService;

    @Override
    public JobResult execute(JobContext context) {
        try {
            for (TenantInitTaskVO task : initializationService.runnableSteps()) {
                if (Thread.currentThread().isInterrupted()) {
                    return JobResult.failure("INTERRUPTED", "Tenant initialization interrupted");
                }

                try {
                    initializationService.initializeStep(task);
                } catch (RuntimeException exception) {
                    log.warn("Tenant initialization step failed, tenantId={}, taskCode={}, errorType={}",
                            task.getTenantId(), task.getTaskCode(), exception.getClass().getSimpleName());
                    initializationService.recordFailure(task);
                }
            }

            return JobResult.success();
        } catch (RuntimeException exception) {
            log.error("Tenant initialization scan failed, errorType={}", exception.getClass().getSimpleName());
            return JobResult.failure("INITIALIZATION_SCAN_FAILED", "Tenant initialization scan failed");
        }
    }
}
