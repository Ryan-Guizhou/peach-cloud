package com.peach.auth.service.scheduler;

import com.peach.auth.service.impl.AvatarCleanupService;
import com.peach.scheduler.annotation.PeachJob;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

/**
 * 独立账号头像的可靠清理任务执行入口。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Indexed
@Component
@RequiredArgsConstructor
@PeachJob(value = "avatarCleanup", jobCode = "auth_avatar_cleanup", jobName = "头像文件补偿清理")
public class AvatarCleanupJob implements JobHandler {
    private final AvatarCleanupService cleanup;

    @Override
    public JobResult execute(JobContext context) {
        cleanup.recoverOrphans();
        for (var task : cleanup.candidates()) {
            if (Thread.currentThread().isInterrupted()) {
                return JobResult.failure("INTERRUPTED", "Avatar cleanup interrupted");
            }
            cleanup.execute(task);
        }
        return JobResult.success();
    }
}
