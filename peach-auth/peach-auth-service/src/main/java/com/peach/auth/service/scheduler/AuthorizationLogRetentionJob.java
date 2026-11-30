package com.peach.auth.service.scheduler;

import com.peach.auth.service.support.LogRetentionType;
import com.peach.scheduler.annotation.PeachJob;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

/**
 * 授权日志六个月清理任务，固定范围与保留期，忽略外部任务参数。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 16:00
 */
@Indexed
@Component
@RequiredArgsConstructor
@PeachJob(value = "authorizationLogRetention", jobCode = "auth_authorization_log_retention",
        jobName = "授权日志六个月清理", description = "全租户清理超过六个自然月的日志")
public class AuthorizationLogRetentionJob implements JobHandler {

    private final LogRetentionJobSupport support;

    /**
     * 执行固定类型日志的过期数据清理。
     * @param context 受管执行上下文，其参数不能改变删除范围
     * @return 清理成功或失败结果
     */
    @Override
    public JobResult execute(JobContext context) {
        return support.execute(LogRetentionType.AUTHORIZATION);
    }
}
