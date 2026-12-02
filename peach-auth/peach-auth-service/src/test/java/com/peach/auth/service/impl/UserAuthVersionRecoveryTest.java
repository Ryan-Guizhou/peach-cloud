package com.peach.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.SelectContextDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.service.support.LoginTicketService;
import com.peach.auth.service.support.TenantLoginAvailability;
import com.peach.auth.vo.LoginContextSelectionVO;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.auth.vo.UserCredentialVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 重新认证后的账号版本恢复不得使旧版本会话重新可用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:20
 */
class UserAuthVersionRecoveryTest {

    private final UserDao users = mock(UserDao.class);

    private final UserOrgDao organizations = mock(UserOrgDao.class);

    private final TenantLoginAvailability availability = mock(TenantLoginAvailability.class);

    private final LoginLockService locks = mock(LoginLockService.class);

    private final LoginPermissionCacheRefresher versions = mock(LoginPermissionCacheRefresher.class);

    private final LoginTicketService tickets = mock(LoginTicketService.class);

    private final DistributedLockTemplate accountLock = mock(DistributedLockTemplate.class);

    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);

    private final UserServiceImpl service = new UserServiceImpl(availability, users, organizations, null, null,
            locks, mock(LoginInitConfigSupport.class), null, versions, accountLock,
            new MockEnvironment(), tickets, mock(TenantOwnerInvitationService.class), mock(PlatformMemberService.class), null, transactionManager, null, null);

    private final SelectContextDTO input = new SelectContextDTO();

    /**
     * 初始化账号授权版本恢复所需的依赖和测试数据。
     */
    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        input.setTicket("fixture-ticket");
        input.setTenantId("tenant-a");
        input.setOrgId("org-a");

        UserVO user = new UserVO();
        user.setUserId("account-a");
        user.setUserCode("account-code");
        UserCredentialVO credential = new UserCredentialVO();
        credential.setUserId("account-a");
        credential.setPassword("fixture-hash");
        credential.setAuthVersion(4L);
        UserOrgVO organization = new UserOrgVO();
        organization.setTenantId("tenant-a");
        organization.setOrgId("org-a");
        when(users.selectById("account-a")).thenReturn(user);
        when(users.selectLoginCredential(eq("account-code"), anyString())).thenReturn(credential);
        when(organizations.selectByUserId("account-a")).thenReturn(List.of(organization));
        when(locks.checkLock("account-code")).thenReturn(new LoginLockStatusVO());
        when(accountLock.call(eq("AUTH_CONTEXT_SWITCH"), eq("account-a"), any())).thenAnswer(call -> {
            Supplier<?> action = call.getArgument(2);
            return action.get();
        });
    }

    /**
     * 验证恢复时先撤销旧授权，再推进并发布新版本。
     */
    @Test
    void shouldRevokeBeforeAdvancingAndPublishingRecoveredVersion() {
        bindTicket(4L);
        when(versions.prepareUserVersionRecovery("account-a", 4L)).thenReturn(true);
        when(versions.publishUserVersion("account-a", 5L)).thenReturn(true);

        try (var tokens = mockStatic(StpUtil.class)) {
            when(users.advanceAuthVersion(eq("account-a"), eq("fixture-hash"), eq(4L), anyString()))
                    .thenAnswer(call -> {
                        tokens.verify(() -> StpUtil.logout("account-a"));
                        return 1;
                    });

            // 模拟租户不可用，确保恢复账号版本后仍不能签发租户会话。
            assertThat(service.selectContext(input).isSuccess()).isFalse();
        }

        var order = inOrder(versions, users);
        order.verify(versions).prepareUserVersionRecovery("account-a", 4L);
        order.verify(users).advanceAuthVersion(eq("account-a"), eq("fixture-hash"), eq(4L), anyString());
        order.verify(versions).publishUserVersion("account-a", 5L);
        verify(versions, never()).publishUserVersion("account-a", 4L);
        verify(availability).isAvailable("account-a", "tenant-a", "org-a");
    }

    /**
     * 验证版本推进冲突时账号仍保持阻断。
     */
    @Test
    void shouldKeepAccountBlockedWhenVersionAdvanceConflicts() {
        bindTicket(4L);
        when(versions.prepareUserVersionRecovery("account-a", 4L)).thenReturn(true);

        try (var tokens = mockStatic(StpUtil.class)) {
            assertThat(service.selectContext(input).isSuccess()).isFalse();
            tokens.verify(() -> StpUtil.logout("account-a"));
        }

        verify(users).advanceAuthVersion(eq("account-a"), eq("fixture-hash"), eq(4L), anyString());
        verify(versions, never()).publishUserVersion(anyString(), anyLong());
    }

    /**
     * 验证已就绪账号无需再次推进授权版本。
     */
    @Test
    void shouldKeepVersionForAnAlreadyReadyAccount() {
        bindTicket(4L);
        when(versions.publishUserVersion("account-a", 4L)).thenReturn(true);

        try (var tokens = mockStatic(StpUtil.class)) {
            assertThat(service.selectContext(input).isSuccess()).isFalse();
            tokens.verifyNoInteractions();
        }

        verify(versions).publishUserVersion("account-a", 4L);
        verify(users, never()).advanceAuthVersion(anyString(), anyString(), anyLong(), anyString());
        verify(availability).isAvailable("account-a", "tenant-a", "org-a");
    }

    /**
     * 验证旧恢复凭据在准备恢复前即被拒绝。
     */
    @Test
    void shouldRejectOldTicketBeforePreparingRecovery() {
        bindTicket(3L);

        assertThat(service.selectContext(input).isSuccess()).isFalse();

        verify(versions, never()).prepareUserVersionRecovery(anyString(), anyLong());
        verify(users, never()).advanceAuthVersion(anyString(), anyString(), anyLong(), anyString());
    }

    /**
     * 创建包含服务端授权范围和账号版本的一次性认证票据。
     * @param version 签发时持久账号版本
     */
    private void bindTicket(long version) {
        when(tickets.consume("fixture-ticket")).thenReturn(new LoginTicketService.Binding(
                "account-a", LoginTicketService.digest("fixture-hash"), version,
                List.of(new LoginContextSelectionVO.Choice("tenant-a", "Tenant", "org-a", "Organization"))));
    }
}
