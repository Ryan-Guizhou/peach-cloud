package com.peach.auth.service.support;

import com.peach.auth.dao.SecurityAuditDao;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * 必须同步持久化的安全审计；披露入口应先经代理提交本审计再返回允许字段。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class SecurityAuditService {
    private final SecurityAuditDao dao;

    /**
     * 认证流程在验证一次性凭证与持久账号版本后同步记录身份安全事件，不创建业务会话。
     * @param userId 已由认证流程验证的稳定账号ID
     * @param action 固定身份动作编码
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void recordVerifiedIdentity(String userId, String action) {
        if (userId == null || !userId.matches("[A-Za-z0-9_-]{1,64}")
                || action == null || !List.of("ACCOUNT_ACTIVATE", "PASSWORD_RESET", "CONTACT_VERIFY", "CONTACT_LOGIN_CHANGE")
                .contains(action)) {
            throw new BusinessException("Verified identity audit metadata is invalid");
        }
        UserContext verified = new UserContext();
        verified.setUserId(userId);
        verified.setAuthDomain("IDENTITY");
        if (dao.insert(UniqueIdFacade.generateUuid(), verified, null, userId, action, "", "VERIFIED_CHALLENGE", DateUtil.nowTime()) != 1) {
            throw new BusinessException("Identity audit persistence failed");
        }
    }

    /**
     * 记录无敏感值的受控动作与理由编码；数据库异常直接阻止操作或披露。
     * @param action 注册动作编码
     * @param targetTenantId 目标真实租户，可与平台操作者域分离
     * @param targetId 目标业务ID
     * @param fieldCodes 注册字段编码
     * @param reasonCode 受控理由或工单编码，禁止自由文本秘密
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void record(String action, String targetTenantId, String targetId, List<String> fieldCodes, String reasonCode) {
        UserContext actor = SecurityContextHolder.get();
        if (actor == null || actor.getUserId() == null || action == null || !action.matches("[A-Z_]{1,64}")
                || reasonCode == null || !reasonCode.matches("[A-Za-z0-9_.:-]{1,100}")
                || targetId == null || !targetId.matches("[A-Za-z0-9_-]{1,64}")
                || fieldCodes == null || fieldCodes.size() > 20
                || fieldCodes.stream().anyMatch(field -> field == null || !field.matches("[A-Z_]{1,64}"))) {
            throw new BusinessException("Security audit metadata is invalid");
        }
        if (dao.insert(UniqueIdFacade.generateUuid(), actor, targetTenantId, targetId, action,
                String.join(",", fieldCodes), reasonCode, DateUtil.nowTime()) != 1) {
            throw new BusinessException("Security audit persistence failed");
        }
    }
}
