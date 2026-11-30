package com.peach.auth.service.scheduler;

import com.peach.auth.service.support.LogRetentionService;
import com.peach.auth.service.support.LogRetentionType;
import com.peach.scheduler.core.JobResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

/**
 * 将清理结果转换为调度结果，避免数据库异常文本泄露 SQL、凭据或业务数据。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 16:00
 */
@Slf4j
@Indexed
@Component
@RequiredArgsConstructor
public class LogRetentionJobSupport {
    private final LogRetentionService service;

    /**
     * 在受管 Handler 中执行清理，失败时向控制面返回固定摘要。
     * @param type 固定日志类型
     * @return 清理成功或失败结果
     */
    public JobResult execute(LogRetentionType type) {
        try {
            service.clean(type);
            return JobResult.success();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return JobResult.failure("INTERRUPTED", "Log retention interrupted");
        } catch (RuntimeException exception) {
            log.error("Log retention failed, type={}, errorType={}", type, exception.getClass().getSimpleName());
            return JobResult.failure("RETENTION_FAILED", "Log retention failed");
        }
    }
}
