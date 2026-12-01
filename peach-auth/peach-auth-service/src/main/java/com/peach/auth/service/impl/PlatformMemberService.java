package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.PlatformMemberDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.vo.PlatformMemberVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 受保护的平台身份及超管任命。
 * 账号、平台成员和角色关系独立；任何平台权限不产生客户业务数据许可。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class PlatformMemberService {

    private final PlatformMemberDao memberDao;

    private final UserDao userDao;

    /**
     * 仅对已通过本次密码认证的账号查询有效平台治理身份。
     * @param userId 已认证账号
     * @return 当前有效超管身份
     */
    public PlatformMemberVO activeSuperAdmin(String userId) {
        if (StringUtil.isBlank(userId)) {
            return null;
        }

        return memberDao.selectSuperAdmin(userId, DateUtil.nowTime());
    }

    /**
     * 在业务治理入口重新核对持久成员版本和受保护角色，不信任客户端或旧快照。
     * @return 当前可信操作者
     */
    public UserContext requireSuperAdmin() {
        UserContext actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null || !"PLATFORM".equals(actor.getAuthDomain())
                        || actor.getTenantId() != null || actor.getOrgId() != null
                        || StringUtil.isBlank(actor.getMemberId()) || actor.getMemberVersion() == null,
                () -> new BusinessException("Platform administrator context is required"));
        PlatformMemberVO member = activeSuperAdmin(actor.getUserId());
        ThrowUtil.throwIf(member == null || !Objects.equals(member.getId(), actor.getMemberId())
                        || !Objects.equals(member.getVersion(), actor.getMemberVersion()),
                () -> new BusinessException("Platform authorization is no longer available"));
        return actor;
    }

    /**
     * 查询平台成员，权限域内重新验证治理身份。
     * @param keyword 查询关键词
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 平台成员分页
     */
    public PageInfo<PlatformMemberVO> pageList(String keyword, int pageNum, int pageSize) {
        requireSuperAdmin();
        ThrowUtil.throwIf(pageNum < 1 || pageSize < 1 || pageSize > 100,
                () -> new BusinessException("Invalid pagination"));
        return PageMethod.startPage(pageNum, pageSize).doSelectPageInfo(() -> memberDao.selectMembers(keyword));
    }

    /**
     * 显式任命另一已有账号为超管，不创建账号或恢复历史成员。
     * @param username 目标账号
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void appointSuperAdmin(String username) {
        var role = memberDao.lockSuperAdminRole();
        ThrowUtil.throwIfNull(role, () -> new BusinessException("Protected platform role is unavailable"));
        UserContext actor = requireSuperAdmin();
        String now = DateUtil.nowTime();
        String userId = userDao.selectInvitableUserId(username, now);
        ThrowUtil.throwIf(StringUtil.isBlank(userId) || Objects.equals(userId, actor.getUserId()),
                () -> new BusinessException("Target account is unavailable"));
        ThrowUtil.throwIf(memberDao.lockMember(userId) != null,
                () -> new BusinessException("Platform membership already exists; use status management"));

        ThrowUtil.throwIf(memberDao.insertMember(UniqueIdFacade.generateUuid(), userId, actor.getUserId(), now) != 1
                        || memberDao.assignSuperAdmin(UniqueIdFacade.generateUuid(), role.getRoleId(),
                        userId, actor.getUserId(), now) != 1,
                () -> new BusinessException("Platform appointment failed"));
        log.info("Platform super administrator appointed, userId={}, actorId={}", userId, actor.getUserId());
    }

    /**
     * 停用或恢复平台成员。禁止自我停用及移除最后有效超管。
     * @param userId 目标账号ID
     * @param version 成员版本
     * @param enabled 是否启用
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void changeStatus(String userId, Long version, boolean enabled) {
        ThrowUtil.throwIfNull(memberDao.lockSuperAdminRole(),
                () -> new BusinessException("Protected platform role is unavailable"));
        UserContext actor = requireSuperAdmin();
        ThrowUtil.throwIf(Objects.equals(actor.getUserId(), userId),
                () -> new BusinessException("Cannot change your own platform membership"));
        PlatformMemberVO member = memberDao.lockMember(userId);
        ThrowUtil.throwIf(member == null || !Objects.equals(version, member.getVersion()),
                () -> new BusinessException("Platform membership changed, refresh and retry"));
        String now = DateUtil.nowTime();
        if (!enabled && activeSuperAdmin(userId) != null) {
            ThrowUtil.throwIf(memberDao.countEnabledSuperAdmins(now) <= 1,
                    () -> new BusinessException("The last platform administrator cannot be disabled"));
        }

        String status = enabled ? "ENABLE" : "DISABLE";
        ThrowUtil.throwIf(memberDao.updateStatus(member.getId(), version, status, actor.getUserId(), now) != 1,
                () -> new BusinessException("Platform membership changed, refresh and retry"));
        log.info("Platform membership status changed, userId={}, status={}, actorId={}", userId, status, actor.getUserId());
    }
}
