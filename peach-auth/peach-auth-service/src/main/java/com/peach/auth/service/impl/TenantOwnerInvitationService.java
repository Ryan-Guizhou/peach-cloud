package com.peach.auth.service.impl;

import com.peach.auth.dao.AuthPartyDao;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantInitTaskDao;
import com.peach.auth.dao.TenantMemberDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.entity.UserOrgDO;
import com.peach.auth.service.support.LoginTicketService;
import com.peach.auth.vo.LoginContextSelectionVO.Choice;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 初始管理员邀请及本人确认；租户、成员、机构关系和角色分配均以真实业务ID限定，
 * 不代替账号设置密码，也不复制旧租户权限。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:30
 */
@Slf4j
@Service
@Indexed
@RequiredArgsConstructor
public class TenantOwnerInvitationService {

    private final AccountSecurityService accountSecurityService;

    private final TenantMemberDao memberDao;

    private final TenantDao tenantDao;

    private final TenantInitTaskDao taskDao;

    private final UserDao userDao;

    private final UserOrgDao userOrgDao;

    private final RoleDao roleDao;

    private final AuthPartyDao authPartyDao;

    /**
     * 与租户创建、任务登记同事务写入待接受成员。
     * @param tenantId 新租户业务ID
     * @param username 管理员现有全局账号
     * @param actorId 创建人业务ID
     * @param now 创建时间
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void registerOwner(String tenantId, String username, String actorId, String now) {
        registerOwner(tenantId, username, null, actorId, now);
    }

    /** 注册已有或待激活的首任管理员账号，密码仅由本人设置。 */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void registerOwner(String tenantId, String username, String email, String actorId, String now) {
        ThrowUtil.throwIf(StringUtil.isBlank(username),
                () -> new BusinessException("Initial administrator account is required"));
        String userId = accountSecurityService.reserveInvitedAccount(username.trim(), email, actorId, now);
        ThrowUtil.throwIf(StringUtil.isBlank(userId) || Objects.equals(userId, actorId),
                () -> new BusinessException("Initial administrator account is unavailable"));
        ThrowUtil.throwIf(memberDao.insertPendingOwner(UniqueIdFacade.generateUuid(),
                        UniqueIdFacade.generateUuid(), tenantId, userId, actorId, now) != 1,
                () -> new BusinessException("Unable to register tenant administrator invitation"));
    }

    /**
     * 仅由已验证当前密码的登录流程调用，返回该账号可接受的最小邀请信息。
     * @param userId 已认证账号ID
     * @return 供一次性票据绑定的选择项
     */
    public List<Choice> pendingChoices(String userId) {
        return memberDao.selectReadyOwnerInvitations(userId).stream()
                .map(invitation -> new Choice(invitation.getTenantId(), invitation.getTenantName(),
                        invitation.getOrgId(), invitation.getOrgName(),
                        invitation.getMemberId(), invitation.getVersion()))
                .toList();
    }

    /**
     * 在账号会话锁内，由已验证并消费的一次性票据确认初始管理员。
     * 成员启用、根机构归属、管理员分配与AUTH_OWNER成功必须同事务提交。
     * @param userId 当前认证账号ID
     * @param userCode 当前认证账号
     * @param credentialDigest 票据保存的认证凭证摘要
     * @param authVersion 票据保存的账号版本
     * @param choice 票据绑定的具体邀请
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void accept(String userId, String userCode, String credentialDigest, Long authVersion, Choice choice) {
        ThrowUtil.throwIf(choice == null || !choice.isInvitation(),
                () -> new BusinessException("Administrator invitation is invalid"));
        var tenant = tenantDao.lockByTenantId(choice.tenantId());
        ThrowUtil.throwIf(tenant == null || !"PENDING".equals(tenant.getStatus())
                        || !"RUNNING".equals(tenant.getInitStatus())
                        || !Objects.equals(tenant.getRootOrgId(), choice.orgId()),
                () -> new BusinessException("Administrator invitation is unavailable"));

        String now = DateUtil.nowTime();
        var credential = userDao.lockLoginCredential(userCode, now);
        ThrowUtil.throwIf(credential == null || !Objects.equals(userId, credential.getUserId())
                        || !Objects.equals(authVersion, credential.getAuthVersion())
                        || credential.getPassword() == null
                        || !Objects.equals(credentialDigest, LoginTicketService.digest(credential.getPassword())),
                () -> new BusinessException("Credentials changed, sign in again"));

        var invitation = memberDao.selectReadyOwnerInvitation(userId, choice.tenantId(),
                choice.invitationId(), choice.invitationVersion());
        ThrowUtil.throwIf(invitation == null || !Objects.equals(invitation.getOrgId(), choice.orgId()),
                () -> new BusinessException("Administrator invitation changed, sign in again"));
        var role = roleDao.selectReservedRole(choice.tenantId(), choice.orgId(), "TENANT_ADMIN");
        ThrowUtil.throwIf(role == null || !"SYSTEM".equals(role.getRoleType())
                        || !"ENABLE".equals(role.getStatus())
                        || (role.getRoleKey() != null && !"TENANT_ADMIN".equals(role.getRoleKey()))
                        || !"TENANT".equals(role.getRoleScope()) || Integer.valueOf(1).equals(role.getIsDelete()),
                () -> new BusinessException("Tenant administrator role is unavailable"));

        ThrowUtil.throwIf(memberDao.acceptOwner(userId, choice.tenantId(), choice.invitationId(),
                        choice.invitationVersion(), now) != 1,
                () -> new BusinessException("Administrator invitation changed, sign in again"));

        UserOrgDO binding = new UserOrgDO();
        binding.setId(UniqueIdFacade.generateUuid());
        binding.setUserId(userId);
        binding.setTenantId(choice.tenantId());
        binding.setOrgId(choice.orgId());
        binding.setIsDefault(0);
        binding.setStatus("ENABLE");
        binding.setIsDelete(0);
        binding.setCreatorId(userId);
        binding.setCreatedTime(now);
        if (!"NONE".equals(tenant.getOrgMode())) {
            userOrgDao.insert(binding);
        }

        AuthPartyDO assignment = new AuthPartyDO();
        assignment.setId(UniqueIdFacade.generateUuid());
        assignment.setTenantId(choice.tenantId());
        assignment.setOrgId(choice.orgId());
        assignment.setRoleCode(role.getRoleCode());
        assignment.setRoleId(role.getRoleId());
        assignment.setUserId(userId);
        assignment.setPartyCode(userCode);
        assignment.setRoleType("SYSTEM");
        assignment.setPartyType("USER");
        assignment.setIsDelete(0);
        assignment.setCreatorId(userId);
        assignment.setCreatedTime(now);
        ThrowUtil.throwIf(authPartyDao.insertTenantOwner(assignment) != 1,
                () -> new BusinessException("Unable to assign tenant administrator role"));
        ThrowUtil.throwIf(taskDao.completeOwnerInvitation(choice.tenantId(), now) != 1,
                () -> new BusinessException("Administrator initialization changed"));
        log.info("Tenant administrator invitation accepted, tenantId={}, userId={}", choice.tenantId(), userId);
    }
}
