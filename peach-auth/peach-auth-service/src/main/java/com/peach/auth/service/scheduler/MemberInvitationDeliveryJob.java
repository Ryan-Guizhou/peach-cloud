package com.peach.auth.service.scheduler;

import com.peach.auth.service.impl.MemberInvitationDeliveryService;
import com.peach.scheduler.annotation.PeachJob;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

/**
 * 通过已有调度链恢复待投递的成员邀请通知。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 00:30
 */
@Indexed
@Component
@RequiredArgsConstructor
@PeachJob(value = "memberInvitationDelivery", jobCode = "auth_member_invitation_delivery", jobName = "成员邀请通知投递")
public class MemberInvitationDeliveryJob implements JobHandler {

    private final MemberInvitationDeliveryService delivery;

    @Override
    public JobResult execute(JobContext context) {
        for (var candidate : delivery.candidates()) {
            if (Thread.currentThread().isInterrupted()) {
                return JobResult.failure("INTERRUPTED", "Member invitation delivery interrupted");
            }
            delivery.deliver(candidate);
        }
        return JobResult.success();
    }
}
