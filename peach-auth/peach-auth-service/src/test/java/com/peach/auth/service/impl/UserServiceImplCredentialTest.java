package com.peach.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.common.PasswordCredentialSupport;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.common.util.InstanceLazyLoader;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.dto.SelectContextDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginTicketService;
import com.peach.auth.vo.LoginContextSelectionVO;
import com.peach.common.response.Response;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.auth.vo.UserCredentialVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.mock.env.MockEnvironment;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 验证本次解密密码实际参与哈希认证，迁移需精确比较且失败不创建会话。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 13:45
 */
class UserServiceImplCredentialTest {

    private final UserDao users = mock(UserDao.class);
    private final UserOrgDao orgs = mock(UserOrgDao.class);
    private final LoginLockService locks = mock(LoginLockService.class);
    private final MockEnvironment environment = new MockEnvironment();
    private final LoginTicketService tickets = mock(LoginTicketService.class);
    private final UserServiceImpl service = new UserServiceImpl(null, users, orgs, null, null,
            locks, mock(LoginInitConfigSupport.class), null, null, null, environment, tickets, mock(TenantOwnerInvitationService.class), mock(PlatformMemberService.class), null, null, null, null);

    /**
     * 验证匹配凭据后继续执行成员身份检查。
     */
    @Test
    void shouldContinueToMembershipChecksForMatchingCredentials() {
        var row = credential(PasswordCredentialSupport.encode("matching-fixture"));
        var profile = new UserVO();
        profile.setUserId(row.getUserId());
        when(users.selectById(row.getUserId())).thenReturn(profile);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of());

        assertThat(attempt("matching-fixture", row, null).getMsg()).contains("not bound");
        verify(locks).clearOnSuccess("credential-regression-user");
        verify(locks, never()).recordFailure("credential-regression-user");
    }

    /**
     * 验证显式选择不属于当前账号的登录上下文时拒绝登录。
     */
    @Test
    void shouldRejectExplicitContextThatIsNotAmongUserBindings() {
        var row = credential(PasswordCredentialSupport.encode("context-fixture"));
        var profile = new UserVO();
        profile.setUserId(row.getUserId());
        var binding = new UserOrgVO();
        binding.setTenantId("other-tenant");
        binding.setOrgId("other-org");
        when(users.selectById(row.getUserId())).thenReturn(profile);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of(binding));

        assertThat(attempt("context-fixture", row, "requested-tenant").getMsg())
                .contains("No matching tenant or organization");
    }

    /**
     * 验证迁移窗口关闭后拒绝历史凭据。
     */
    @Test
    void shouldRejectLegacyWhenMigrationWindowIsClosed() {
        var row = credential(Base64.getEncoder().encodeToString("legacy-fixture".getBytes(StandardCharsets.UTF_8)));
        when(locks.recordFailure(anyString())).thenReturn(new LoginLockStatusVO());

        assertThat(attempt("legacy-fixture", row, null).getMsg()).contains("incorrect");
        verifyNoInteractions(orgs);
    }

    /**
     * 验证仅在历史密码完全匹配时升级凭据，再建立登录会话。
     */
    @Test
    void shouldUpgradeOnlyExactlyMatchingLegacyPasswordBeforeCreatingSession() {
        environment.setProperty("peach.auth.legacy-password-upgrade-until", Instant.now().plusSeconds(60).toString());
        var plain = " legacy-test ";
        var row = credential(Base64.getEncoder().encodeToString(plain.getBytes(StandardCharsets.UTF_8)));
        var profile = new UserVO();
        profile.setUserId(row.getUserId());
        when(users.selectById(row.getUserId())).thenReturn(profile);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of());
        when(users.upgradeCredential(eq(row.getUserId()), eq(row.getPassword()), anyString(), anyString()))
                .thenAnswer(call -> {
                    String upgraded = call.getArgument(2);
                    assertThat(PasswordCredentialSupport.isHashed(upgraded)).isTrue();
                    assertThat(PasswordCredentialSupport.matches(plain, upgraded, false)).isTrue();
                    return 1;
                });

        assertThat(attempt(plain, row, null).getMsg()).contains("not bound");
        verify(locks).clearOnSuccess("credential-regression-user");
    }

    /**
     * 验证历史凭据升级期间发生并发修改时拒绝登录。
     */
    @Test
    void shouldRejectWhenCredentialChangedDuringLegacyUpgrade() {
        environment.setProperty("peach.auth.legacy-password-upgrade-until", Instant.now().plusSeconds(60).toString());
        var row = credential(Base64.getEncoder().encodeToString("legacy-fixture".getBytes(StandardCharsets.UTF_8)));
        when(users.upgradeCredential(eq(row.getUserId()), eq(row.getPassword()), anyString(), anyString())).thenReturn(0);

        assertThat(attempt("legacy-fixture", row, null).getMsg()).contains("Credentials changed");
        verifyNoInteractions(orgs);
    }

    /**
     * 验证存储凭据不匹配时不会建立登录状态。
     */
    @Test
    void shouldRejectMismatchedStoredCredentialBeforeCreatingLoginState() {
        var row = credential(PasswordCredentialSupport.encode("different-fixture"));
        when(locks.recordFailure(anyString())).thenReturn(new LoginLockStatusVO());

        assertThat(attempt("submitted-fixture", row, null).getMsg()).contains("incorrect");
        verify(locks).recordFailure("credential-regression-user");
        verifyNoInteractions(orgs);
    }

    /**
     * 验证存在多个绑定时返回选择信息而不创建业务会话。
     */
    @Test
    void shouldReturnSelectionWithoutCreatingBusinessSessionForMultipleBindings() {
        var row = credential(PasswordCredentialSupport.encode("multi-space-fixture"));
        var profile = new UserVO();
        profile.setUserId(row.getUserId());
        when(users.selectById(row.getUserId())).thenReturn(profile);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of(
                binding("tenant-a", "org-a"), binding("tenant-b", "org-b")));
        when(tickets.issue(eq(row.getUserId()), eq(row.getPassword()), anyLong(), anyList()))
                .thenReturn("opaque-ticket-fixture");

        Response result = attempt("multi-space-fixture", row, null);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isInstanceOfSatisfying(LoginContextSelectionVO.class, selection -> {
            assertThat(selection.getLoginState()).isEqualTo("CONTEXT_REQUIRED");
            assertThat(selection.getTicket()).isEqualTo("opaque-ticket-fixture");
            assertThat(selection.getChoices()).hasSize(2);
            assertThat(selection.getExpiresInSeconds()).isEqualTo(LoginTicketService.TTL_SECONDS);
        });
    }

    /**
     * 验证已消费或过期选择票据在读取账号前被拒绝。
     */
    @Test
    void shouldRejectConsumedOrExpiredTicketBeforeReadingAccount() {
        var request = selectionRequest();
        try (var sessions = mockStatic(StpUtil.class)) {
            assertThat(service.selectContext(request).isSuccess()).isFalse();
            sessions.verifyNoInteractions();
        }
        verify(tickets).consume(request.getTicket());
        verifyNoInteractions(users, orgs, locks);
    }

    /**
     * 验证票据无法用于认证候选范围之外的空间。
     */
    @Test
    void shouldRejectTicketForSpaceNotIncludedInAuthenticatedChoices() {
        var request = selectionRequest();
        when(tickets.consume(request.getTicket())).thenReturn(new LoginTicketService.Binding(
                "credential-regression-id", "digest-fixture", 0L,
                List.of(new LoginContextSelectionVO.Choice("other-tenant", "Other", "other-org", "Other"))));

        try (var sessions = mockStatic(StpUtil.class)) {
            assertThat(service.selectContext(request).isSuccess()).isFalse();
            sessions.verifyNoInteractions();
        }
        verifyNoInteractions(users, orgs, locks);
    }

    /**
     * 验证凭据变更后旧选择票据不可使用。
     */
    @Test
    void shouldRejectTicketAfterCredentialHasChanged() {
        var request = selectionRequest();
        var profile = new UserVO();
        profile.setUserId("credential-regression-id");
        profile.setUserCode("credential-regression-user");
        when(tickets.consume(request.getTicket())).thenReturn(new LoginTicketService.Binding(
                profile.getUserId(), LoginTicketService.digest("old-credential"), 0L,
                List.of(new LoginContextSelectionVO.Choice("tenant-a", "Tenant", "org-a", "Org"))));
        when(users.selectById(profile.getUserId())).thenReturn(profile);
        when(users.selectLoginCredential(eq(profile.getUserCode()), anyString())).thenReturn(credential("new-credential"));

        try (var sessions = mockStatic(StpUtil.class)) {
            assertThat(service.selectContext(request).isSuccess()).isFalse();
            sessions.verifyNoInteractions();
        }
        verifyNoInteractions(orgs);
    }

    /**
     * 验证成员身份撤销后旧选择票据不可使用。
     */
    @Test
    void shouldRejectTicketAfterMembershipHasBeenRevoked() {
        var request = selectionRequest();
        var profile = new UserVO();
        profile.setUserId("credential-regression-id");
        profile.setUserCode("credential-regression-user");
        var row = credential("credential-fixture");
        when(tickets.consume(request.getTicket())).thenReturn(new LoginTicketService.Binding(
                profile.getUserId(), LoginTicketService.digest(row.getPassword()), 0L,
                List.of(new LoginContextSelectionVO.Choice("tenant-a", "Tenant", "org-a", "Org"))));
        when(users.selectById(profile.getUserId())).thenReturn(profile);
        when(users.selectLoginCredential(eq(profile.getUserCode()), anyString())).thenReturn(row);
        when(locks.checkLock(profile.getUserCode())).thenReturn(new LoginLockStatusVO());
        when(orgs.selectByUserId(profile.getUserId())).thenReturn(List.of(binding("tenant-b", "org-b")));

        try (var sessions = mockStatic(StpUtil.class)) {
            assertThat(service.selectContext(request).isSuccess()).isFalse();
            sessions.verifyNoInteractions();
        }
    }

    /**
     * 构造指定租户与机构的成员绑定测试对象。
     * @param tenantId 租户标识
     * @param orgId 机构标识
     * @return 成员绑定测试对象
     */
    private UserOrgVO binding(String tenantId, String orgId) {
        var binding = new UserOrgVO();
        binding.setTenantId(tenantId);
        binding.setOrgId(orgId);
        return binding;
    }

    /**
     * 构造包含测试选择票据和目标上下文的请求。
     * @return 登录上下文选择请求
     */
    private SelectContextDTO selectionRequest() {
        var request = new SelectContextDTO();
        request.setTicket("a".repeat(43));
        request.setTenantId("tenant-a");
        request.setOrgId("org-a");
        return request;
    }

    @Test
    void shouldRejectUnavailableSelfRegistration() {
        assertThat(service.register(new RegisterDTO()).isSuccess()).isFalse();
        verifyNoInteractions(users, orgs, locks);
    }

    /**
     * 构造仅供认证查询的凭证投影。
     * @param password 测试凭证存储值
     * @return 专用投影
     */
    private UserCredentialVO credential(String password) {
        var row = new UserCredentialVO();
        row.setUserId("credential-regression-id");
        row.setPassword(password);
        row.setAuthVersion(0L);
        return row;
    }

    /**
     * 执行认证并确保这些失败或无机构的场景不会创建任何令牌。
     * @param plaintext 模拟 RSA 解密结果
     * @param row 模拟数据库凭证
     * @param tenant 可选请求租户
     * @return 服务响应
     */
    private Response attempt(String plaintext, UserCredentialVO row, String tenant) {
        var request = new LoginDTO();
        request.setUsername("credential-regression-user");
        request.setPassword("ciphertext-fixture");
        request.setTenantId(tenant);
        when(locks.checkLock(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(users.selectLoginCredential(eq(request.getUsername()), anyString())).thenReturn(row);

        try (var loader = mockStatic(InstanceLazyLoader.class)) {
            loader.when(() -> InstanceLazyLoader.getInstance(RedissonClient.class))
                    .thenReturn(mock(RedissonClient.class));

            try (var rsa = mockStatic(RsaPasswordUtil.class);
                 var sessions = mockStatic(StpUtil.class)) {
                rsa.when(() -> RsaPasswordUtil.decrypt(request.getPassword())).thenReturn(plaintext);
                Response result = service.login(request);
                sessions.verifyNoInteractions();
                return result;
            }
        }
    }
}
