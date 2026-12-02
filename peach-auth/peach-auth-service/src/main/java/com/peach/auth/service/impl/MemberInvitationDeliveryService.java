package com.peach.auth.service.impl;

import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.dao.TenantMemberDao;
import com.peach.auth.service.support.AccountChallengeDelivery;
import com.peach.auth.vo.MemberInvitationDeliveryVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 成员记录是邀请通知可靠投递真源，调度重复、失败或进程中断均可恢复。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 00:30
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class MemberInvitationDeliveryService {

    private final TenantMemberDao members;

    private final AccountChallengeDelivery delivery;

    public List<MemberInvitationDeliveryVO> candidates() {
        return members.invitationDeliveries(DateUtil.nowTime());
    }

    /** 认领先提交，网络不置于数据库事务内；幂等键固定为成员及邀请版本。 */
    public void deliver(MemberInvitationDeliveryVO candidate) {
        if (members.claimInvitationDelivery(candidate, DateUtil.nowTime(), after(300)) != 1) {
            return;
        }
        try {
            String target = SensitiveFieldCipher.decrypt(candidate.getEmail());
            ThrowUtil.throwIf(target == null, () -> new BusinessException("Invitation contact is unavailable"));
            delivery.sendInvitation(target, candidate.getUserCode(), candidate.getMemberId() + ":" + candidate.getVersion());
            members.finishInvitationDelivery(candidate, "SENT", DateUtil.nowTime(), null);
        } catch (RuntimeException exception) {
            int attempts = candidate.getAttempts() + 1;
            members.finishInvitationDelivery(candidate, attempts >= 10 ? "FAILED" : "PENDING", DateUtil.nowTime(),
                    attempts >= 10 ? null : after(Math.min(3600, 30 * (1 << Math.min(7, attempts - 1)))));
            log.warn("Member invitation delivery awaits retry, memberId={}, errorType={}",
                    candidate.getMemberId(), exception.getClass().getSimpleName());
        }
    }

    private String after(int seconds) {
        return LocalDateTime.now().plusSeconds(seconds).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
