package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantMemberDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.MemberCommandDTO;
import com.peach.auth.dto.MemberRevealDTO;
import com.peach.auth.qo.MemberQO;
import com.peach.auth.qo.UserQO;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.service.support.IdentityContactSupport;
import com.peach.auth.service.support.LoginTicketService;
import com.peach.auth.service.support.SecurityAuditService;
import com.peach.auth.vo.LoginContextSelectionVO.Choice;
import com.peach.auth.vo.MemberVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.satoken.data.DataAuthorization;
import com.peach.satoken.data.DataAuthorizationProvider;
import com.peach.satoken.data.RecordOwnership;
import com.peach.satoken.data.AuthorizationWriteGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * 真实租户成员生命周期、工作联系方式和机构归属，不代改全局账号。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class MemberService {
    private final TenantMemberDao members;
    private final TenantDao tenants;
    private final UserDao users;
    private final UserOrgDao userOrganizations;
    private final OrganizationDao organizations;
    private final AccountSecurityService accounts;
    private final IdentityContactSupport contacts;
    private final DataAuthorizationProvider authorizations;
    private final AuthorizationChangeService changes;

    private final SecurityAuditService audit;

    private final AuthorizationWriteGuard writeGuard;

    /** 受保护管理员任免与末位保护在同一个租户修订锁内完成。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void administrator(MemberCommandDTO input) {
        var actor = AdminScope.actor();
        writeGuard.requireCurrent();
        changes.beginTenantChange(actor.getTenantId());
        String now = DateUtil.nowTime();
        ThrowUtil.throwIf(members.countMemberAdministrator(actor.getTenantId(), actor.getUserId(), now) == 0,
                () -> new BusinessException("Only an active tenant administrator may appoint administrators"));
        MemberVO member = requireMember(input);
        ThrowUtil.throwIf(!"ENABLE".equals(member.getStatus()) || !("ENABLE".equals(input.getStatus()) || "DISABLE".equals(input.getStatus())),
                () -> new BusinessException("An active member and explicit appointment status are required"));
        boolean current = members.countMemberAdministrator(actor.getTenantId(), member.getUserId(), now) > 0;
        boolean appoint = "ENABLE".equals(input.getStatus());
        ThrowUtil.throwIf(current == appoint, () -> new BusinessException("Administrator appointment already has this status"));
        ThrowUtil.throwIf(!appoint && members.countActiveAdministrators(actor.getTenantId(), now) <= 1,
                () -> new BusinessException("The last effective tenant administrator cannot be revoked"));
        int changed = appoint
                ? members.appointAdministrator(actor.getTenantId(), member.getUserId(), UniqueIdFacade.generateUuid(), actor.getUserId(), now)
                : members.revokeAdministrator(actor.getTenantId(), member.getUserId(), actor.getUserId(), now);
        ThrowUtil.throwIf(changed < 1 || members.advanceMemberVersion(actor.getTenantId(), member.getMemberId(),
                        member.getVersion(), actor.getUserId(), now) != 1,
                () -> new BusinessException("Administrator appointment changed, refresh and retry"));
        audit.record(appoint ? "TENANT_ADMIN_APPOINT" : "TENANT_ADMIN_REVOKE", actor.getTenantId(),
                member.getMemberId(), List.of(), "ADMINISTRATION");
    }

    /** 登录调用方已验证密码，返回该目标租户的稳定成员身份。 */
    public MemberVO activeIdentity(String tenantId, String userId) {
        return members.selectActiveMember(tenantId, userId);
    }

    /** 使用与COUNT相同的逐路径范围进行分页，普通目录最多输出工作联系方式掩码。 */
    public PageInfo<MemberVO> pageList(MemberQO query) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(query.getPageNum() == null || query.getPageNum() < 1 || query.getPageSize() == null
                        || query.getPageSize() < 1 || query.getPageSize() > 100,
                () -> new BusinessException("Invalid pagination"));
        DataAuthorization authorization = authorizations.authorize("MEMBER", "LIST");
        PageInfo<MemberVO> result = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> members.selectMemberRows(actor.getTenantId(), query, authorization));
        for (MemberVO member : result.getList()) {
            project(member, authorization);
        }
        return result;
    }

    /** 主键查询仍受独立详情操作与同路径记录许可约束。 */
    public MemberVO selectById(String memberId) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(memberId == null || memberId.length() != 32,
                () -> new BusinessException("Member ID is required"));
        MemberQO query = new MemberQO();
        query.setMemberId(memberId);
        DataAuthorization authorization = authorizations.authorize("MEMBER", "DETAIL");
        List<MemberVO> rows = members.selectMemberRows(actor.getTenantId(), query, authorization);
        ThrowUtil.throwIf(rows.size() != 1, () -> new BusinessException("Member is not available in the permitted scope"));
        MemberVO result = rows.getFirst();
        project(result, authorization);
        return result;
    }

    /** 旧用户目录复用成员授权链，只保留兼容身份字段，不输出个人联系方式。 */
    public PageInfo<UserVO> legacyUserPage(UserQO query) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(query.getDefaultTenantId() != null && !actor.getTenantId().equals(query.getDefaultTenantId())
                        || query.getUserIdList() != null && query.getUserIdList().size() > 100,
                () -> new BusinessException("Invalid member directory filters"));
        MemberQO translated = new MemberQO();
        translated.setPageNum(query.getPageNum());
        translated.setPageSize(query.getPageSize());
        translated.setKeyword(query.getUsername());
        translated.setUserId(query.getUserId());
        translated.setUserIds(query.getUserIdList());
        translated.setOrgId(query.getDefaultOrgId());
        PageInfo<MemberVO> page = pageList(translated);
        PageInfo<UserVO> result = new PageInfo<>();
        BeanUtils.copyProperties(page, result, "list");
        result.setList(page.getList().stream().map(this::identityProjection).toList());
        return result;
    }

    /** 旧账号主键详情也使用成员DETAIL许可，不能读取全局账号秘密或个人联系方式。 */
    public UserVO legacyUserById(String userId) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(userId == null || userId.isBlank(), () -> new BusinessException("User ID is required"));
        MemberQO query = new MemberQO();
        query.setUserId(userId);
        DataAuthorization authorization = authorizations.authorize("MEMBER", "DETAIL");
        List<MemberVO> rows = members.selectMemberRows(actor.getTenantId(), query, authorization);
        ThrowUtil.throwIf(rows.size() != 1, () -> new BusinessException("User is not available in the permitted scope"));
        return identityProjection(rows.getFirst());
    }

    /** 新建邀请关系，不复活已撤销成员、不设置他人密码、不自动赋予角色。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void invite(MemberCommandDTO input) {
        var actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        DataAuthorization authorization = authorizations.authorize("MEMBER", "ADD");
        authorization.requireRecord(new RecordOwnership(actor.getTenantId(), null, null, null));
        String now = DateUtil.nowTime();
        String userId = accounts.reserveInvitedAccount(input.getUserCode(), input.getInvitationEmail(), actor.getUserId(), now);
        ThrowUtil.throwIf(members.insertPendingMember(UniqueIdFacade.generateUuid(), UniqueIdFacade.generateUuid(),
                        actor.getTenantId(), userId, actor.getUserId(), now) != 1,
                () -> new BusinessException("Unable to invite member"));
        log.info("Tenant member invited, tenantId={}, userId={}, actorId={}", actor.getTenantId(), userId, actor.getUserId());
    }

    /** 管理员显式重发待本人接受的通知，旧选择票据因版本变化失效。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void resend(MemberCommandDTO input) {
        var actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        MemberVO member = requireMember(input);
        authorizations.authorize("MEMBER", "ADD").requireRecord(tenantOwnership(member));
        ThrowUtil.throwIf(!"PENDING".equals(member.getStatus())
                        || members.resendInvitation(actor.getTenantId(), member.getMemberId(), member.getVersion(),
                        actor.getUserId(), DateUtil.nowTime()) != 1,
                () -> new BusinessException("Only a pending invitation can be resent"));
    }

    /** 登录认证后展示本人待接受邀请；不是可直接使用的业务空间。 */
    public List<Choice> pendingChoices(String userId) {
        return members.selectPendingMemberInvitations(userId).stream().map(row -> new Choice(row.getTenantId(),
                row.getTenantName(), null, null, row.getMemberId(), row.getVersion())).toList();
    }

    /** 邀请类型由数据库决定，不允许客户端将普通邀请提升为OWNER。 */
    public boolean isMemberInvitation(String userId, Choice choice) {
        return members.selectPendingMemberInvitations(userId).stream().anyMatch(row ->
                Objects.equals(row.getTenantId(), choice.tenantId()) && Objects.equals(row.getMemberId(), choice.invitationId())
                        && Objects.equals(row.getVersion(), choice.invitationVersion()));
    }

    /** 在已消费的账号票据和账号锁内接受普通成员邀请，不赋角色或扩大机构范围。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void accept(String userId, String userCode, String credentialDigest, Long authVersion, Choice choice) {
        changes.beginTenantChange(choice.tenantId());
        var tenant = tenants.lockByTenantId(choice.tenantId());
        ThrowUtil.throwIf(tenant == null || !"ACTIVE".equals(tenant.getStatus()) || !"SUCCESS".equals(tenant.getInitStatus()),
                () -> new BusinessException("Invitation tenant is unavailable"));
        var credential = users.lockLoginCredential(userCode, DateUtil.nowTime());
        ThrowUtil.throwIf(credential == null || !userId.equals(credential.getUserId())
                        || !Objects.equals(authVersion, credential.getAuthVersion())
                        || credential.getPassword() == null
                        || !Objects.equals(credentialDigest, LoginTicketService.digest(credential.getPassword())),
                () -> new BusinessException("Credentials changed, sign in again"));
        ThrowUtil.throwIf(!isMemberInvitation(userId, choice)
                        || members.acceptMember(choice.tenantId(), choice.invitationId(), userId,
                        choice.invitationVersion(), DateUtil.nowTime()) != 1,
                () -> new BusinessException("Invitation changed, sign in again"));
        log.info("Tenant invitation accepted, tenantId={}, userId={}", choice.tenantId(), userId);
    }

    /** 停用成员立即使该租户旧授权失效；域锁下保护最后有效管理员。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void status(MemberCommandDTO input) {
        var actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        ThrowUtil.throwIf(!Set.of("ENABLE", "DISABLE").contains(Objects.toString(input.getStatus(), "")),
                () -> new BusinessException("Invalid member state"));
        MemberVO member = requireMember(input);
        authorizations.authorize("MEMBER", "UPDATE").requireRecord(tenantOwnership(member));
        String now = DateUtil.nowTime();
        ThrowUtil.throwIf("DISABLE".equals(input.getStatus())
                        && members.countMemberAdministrator(actor.getTenantId(), member.getUserId(), now) > 0
                        && members.countActiveAdministrators(actor.getTenantId(), now) <= 1,
                () -> new BusinessException("The last effective tenant administrator cannot be disabled"));
        ThrowUtil.throwIf("PENDING".equals(member.getStatus()) || Objects.equals(member.getStatus(), input.getStatus()),
                () -> new BusinessException("Pending invitations must be accepted by the account owner"));
        ThrowUtil.throwIf(members.changeMemberStatus(actor.getTenantId(), input, actor.getUserId(), now) != 1,
                () -> new BusinessException("Member changed, refresh and retry"));
    }

    /** 联系方式编辑按独立字段许可，不接受掩码作为真实新值。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(MemberCommandDTO input) {
        var actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        MemberVO member = requireMember(input);
        DataAuthorization authorization = authorizations.authorize("MEMBER", "UPDATE");
        List<RecordOwnership> ownerships = ownerships(member);
        ThrowUtil.throwIf(ownerships.stream().noneMatch(record -> authorization.paths().stream().anyMatch(path -> path.allows(record))),
                () -> new BusinessException("Member is outside the authorized scope"));
        ThrowUtil.throwIf(input.getMobilePhone() == null && input.getWorkEmail() == null,
                () -> new BusinessException("No work contact changes were supplied"));
        String mobile = null;
        String email = null;
        if (input.getMobilePhone() != null) {
            requireEditable(authorization, ownerships, "WORK_MOBILE_PHONE");
            mobile = input.getMobilePhone().isBlank() ? null
                    : SensitiveFieldCipher.encrypt(contacts.normalize("MOBILE_PHONE", input.getMobilePhone()));
        }
        if (input.getWorkEmail() != null) {
            requireEditable(authorization, ownerships, "WORK_EMAIL");
            email = input.getWorkEmail().isBlank() ? null
                    : SensitiveFieldCipher.encrypt(contacts.normalize("EMAIL", input.getWorkEmail()));
        }
        ThrowUtil.throwIf(members.updateWorkContacts(actor.getTenantId(), input, mobile, email, actor.getUserId(), DateUtil.nowTime()) != 1,
                () -> new BusinessException("Member changed, refresh and retry"));
    }

    /** 完整替换机构归属是租户级操作，不能借机构管理员身份改掉其他机构关系。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void organizations(MemberCommandDTO input) {
        var actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        MemberVO member = requireMember(input);
        authorizations.authorize("MEMBER", "UPDATE").requireRecord(tenantOwnership(member));
        var tenant = tenants.lockByTenantId(actor.getTenantId());
        List<String> ids = input.getOrgIds();
        ThrowUtil.throwIf(ids == null || ids.size() > 100 || new HashSet<>(ids).size() != ids.size()
                        || ids.stream().anyMatch(id -> id == null || id.length() != 32),
                () -> new BusinessException("Invalid organization assignments"));
        ThrowUtil.throwIf("NONE".equals(tenant.getOrgMode()) && !ids.isEmpty(),
                () -> new BusinessException("This tenant does not use business organizations"));
        ThrowUtil.throwIf(input.getDefaultOrgId() != null && !ids.contains(input.getDefaultOrgId()),
                () -> new BusinessException("Default organization must belong to this member"));
        ThrowUtil.throwIf(!ids.isEmpty() && members.countAssignableOrganizations(actor.getTenantId(), ids) != ids.size(),
                () -> new BusinessException("Organizations are unavailable in this tenant"));
        String now = DateUtil.nowTime();
        ThrowUtil.throwIf(members.advanceMemberVersion(actor.getTenantId(), member.getMemberId(), member.getVersion(), actor.getUserId(), now) != 1,
                () -> new BusinessException("Member changed, refresh and retry"));
        userOrganizations.disableMemberOrganizations(actor.getTenantId(), member.getUserId(), actor.getUserId(), now);
        for (String orgId : ids) {
            userOrganizations.assignMemberOrganization(UniqueIdFacade.generateUuid(), actor.getTenantId(), member.getUserId(),
                    orgId, Objects.equals(orgId, input.getDefaultOrgId()), actor.getUserId(), now);
        }
    }

    /** 独立REVEAL操作只披露同路径允许的字段；同步审计失败则不返回任何明文。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Map<String, String> reveal(MemberRevealDTO input) {
        writeGuard.requireCurrent();
        var actor = AdminScope.actor();
        tenants.lockByTenantId(actor.getTenantId());
        MemberVO member = members.lockMember(actor.getTenantId(), input.getMemberId());
        ThrowUtil.throwIf(member == null || !"ENABLE".equals(member.getStatus()),
                () -> new BusinessException("Member is unavailable"));
        List<String> fields = input.getFieldCodes();
        ThrowUtil.throwIf(fields == null || fields.isEmpty() || fields.size() > 2
                        || fields.stream().distinct().count() != fields.size()
                        || !Set.of("WORK_MOBILE_PHONE", "WORK_EMAIL").containsAll(fields),
                () -> new BusinessException("Invalid reveal fields"));
        DataAuthorization authorization = authorizations.authorize("MEMBER", "REVEAL");
        List<RecordOwnership> records = ownerships(member);
        for (String field : fields) {
            ThrowUtil.throwIf(records.stream().noneMatch(record -> "FULL".equals(authorization.fieldMode(record, field))),
                    () -> new BusinessException("Explicit same-path reveal permission is missing"));
        }
        audit.record("MEMBER_REVEAL", actor.getTenantId(), member.getMemberId(), fields, input.getReasonCode());
        Map<String, String> result = new LinkedHashMap<>();
        for (String field : fields) {
            String cipher = "WORK_EMAIL".equals(field) ? member.getWorkEmail() : member.getMobilePhone();
            String plain = SensitiveFieldCipher.decrypt(cipher);
            ThrowUtil.throwIf(cipher != null && plain == null, () -> new BusinessException("Contact decryption failed"));
            result.put(field, plain);
        }
        return result;
    }

    /**
     * 在当前管理租户内锁定成员并核对命令版本，不存在或并发变更时拒绝。
     * @param input 包含成员业务ID和预期版本的命令
     * @return 已锁定且版本一致的成员
     * @throws BusinessException 校验或授权条件不满足
     */
    private MemberVO requireMember(MemberCommandDTO input) {
        MemberVO row = members.lockMember(AdminScope.actor().getTenantId(), input.getMemberId());
        ThrowUtil.throwIf(row == null || input.getVersion() == null || !Objects.equals(input.getVersion(), row.getVersion()),
                () -> new BusinessException("Member changed, refresh and retry"));
        return row;
    }

    private RecordOwnership tenantOwnership(MemberVO member) {
        return new RecordOwnership(member.getTenantId(), null, null, member.getUserId());
    }

    /**
     * 读取成员真实机构归属并组装租户及机构级所有权，供完整路径授权判断。
     * @param member 已限定租户的成员投影
     * @return 当前成员的记录所有权集合
     */
    private List<RecordOwnership> ownerships(MemberVO member) {
        List<RecordOwnership> records = new ArrayList<>();
        records.add(tenantOwnership(member));
        List<String> orgIds = members.selectMemberOrganizations(member.getTenantId(), member.getUserId());
        member.setOrgIds(orgIds);
        for (String id : orgIds) {
            var org = organizations.selectById(id);
            if (org != null && member.getTenantId().equals(org.getTenantId())) {
                records.add(new RecordOwnership(member.getTenantId(), org.getOrgId(), org.getOrgPath(), member.getUserId()));
            }
        }
        return records;
    }

    /**
     * 根据同一路径的字段许可投影成员目录，工作联系方式仅脱敏展示或隐藏。
     * @param member 待安全投影的成员记录
     * @param authorization 完整数据授权路径
     */
    private void project(MemberVO member, DataAuthorization authorization) {
        member.setAdministrator(members.countMemberAdministrator(member.getTenantId(), member.getUserId(), DateUtil.nowTime()) > 0);
        List<RecordOwnership> records = ownerships(member);
        boolean mobile = records.stream().anyMatch(record -> !"DENY".equals(authorization.fieldMode(record, "WORK_MOBILE_PHONE")));
        boolean email = records.stream().anyMatch(record -> !"DENY".equals(authorization.fieldMode(record, "WORK_EMAIL")));
        member.setMobilePhone(mobile ? DesensitizeUtil.maskMobile(SensitiveFieldCipher.decrypt(member.getMobilePhone())) : null);
        member.setWorkEmail(email ? DesensitizeUtil.maskEmail(SensitiveFieldCipher.decrypt(member.getWorkEmail())) : null);
    }

    /**
     * 要求至少一条允许该记录且明确授予字段编辑权的完整路径，否则拒绝修改。
     * @param authorization 完整数据授权路径
     * @param records 目标成员记录所有权
     * @param field 已注册字段编码
     * @throws BusinessException 校验或授权条件不满足
     */
    private void requireEditable(DataAuthorization authorization, List<RecordOwnership> records, String field) {
        boolean allowed = records.stream().anyMatch(record -> authorization.paths().stream()
                .filter(path -> path.allows(record)).anyMatch(path -> path.fields() != null && path.fields().stream()
                        .anyMatch(grant -> field.equals(grant.fieldCode()) && grant.editable())));
        ThrowUtil.throwIf(!allowed, () -> new BusinessException("Work contact editing permission is missing"));
    }

    /**
     * 只提取成员对应的账号展示字段，不复制工作联系方式或角色关系。
     * @param member 成员安全投影
     * @return 账号身份展示投影
     */
    private UserVO identityProjection(MemberVO member) {
        UserVO user = new UserVO();
        user.setUserId(member.getUserId());
        user.setUserCode(member.getUserCode());
        user.setUserName(member.getUserName());
        user.setStatus(member.getStatus());
        return user;
    }
}
