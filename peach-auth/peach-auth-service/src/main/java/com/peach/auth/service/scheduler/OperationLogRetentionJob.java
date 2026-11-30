package com.peach.auth.service.scheduler;

import com.peach.auth.service.support.LogRetentionType;
import com.peach.scheduler.annotation.PeachJob;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

/**
 * 操作日志六个月清理任务，固定范围与保留期，忽略外部任务参数。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 16:00
 */
@Slf4j
@Indexed
@Component
@RequiredArgsConstructor
@PeachJob(value = "operationLogRetention", jobCode = "auth_operation_log_retention",
        jobName = "操作日志六个月清理", description = "全租户清理超过六个自然月的日志")
public class OperationLogRetentionJob implements JobHandler {

    private final LogRetentionJobSupport support;

    /**
     * 执行固定类型日志的过期数据清理。
     * @param context 受管执行上下文，其参数不能改变删除范围
     * @return 清理成功或失败结果
     */
    @Override
    public JobResult execute(JobContext context) {
        if (context != null) {
            log.info("Operation log retention started, executionId={}, jobCode={}",
                    context.executionId(), context.jobCode());
        }
        return support.execute(LogRetentionType.OPERATION);
    }
}
