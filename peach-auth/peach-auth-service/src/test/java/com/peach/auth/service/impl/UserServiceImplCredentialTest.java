package com.peach.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.common.PasswordCredentialSupport;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.common.util.InstanceLazyLoader;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.LoginInitConfigSupport;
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
    private final UserServiceImpl service = new UserServiceImpl(null, users, orgs, null, null,
            locks, mock(LoginInitConfigSupport.class), null, null, null, environment, null);

    @Test
    void shouldContinueToMembershipChecksForMatchingCredentials() {
        var row = credential(PasswordCredentialSupport.encode("matching-fixture"));
        var profile = new UserVO();
        profile.setUserId(row.getUserId());
        when(users.selectById(row.getUserId())).thenReturn(profile);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of());

        assertThat(attempt("matching-fixture", row, null)).contains("not bound");
        verify(locks).clearOnSuccess("credential-regression-user");
        verify(locks, never()).recordFailure("credential-regression-user");
    }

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

        assertThat(attempt("context-fixture", row, "requested-tenant"))
                .contains("No matching tenant or organization");
    }

    @Test
    void shouldRejectLegacyWhenMigrationWindowIsClosed() {
        var row = credential(Base64.getEncoder().encodeToString("legacy-fixture".getBytes(StandardCharsets.UTF_8)));
        when(locks.recordFailure(anyString())).thenReturn(new LoginLockStatusVO());

        assertThat(attempt("legacy-fixture", row, null)).contains("incorrect");
        verifyNoInteractions(orgs);
    }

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

        assertThat(attempt(plain, row, null)).contains("not bound");
        verify(locks).clearOnSuccess("credential-regression-user");
    }

    @Test
    void shouldRejectWhenCredentialChangedDuringLegacyUpgrade() {
        environment.setProperty("peach.auth.legacy-password-upgrade-until", Instant.now().plusSeconds(60).toString());
        var row = credential(Base64.getEncoder().encodeToString("legacy-fixture".getBytes(StandardCharsets.UTF_8)));
        when(users.upgradeCredential(eq(row.getUserId()), eq(row.getPassword()), anyString(), anyString())).thenReturn(0);

        assertThat(attempt("legacy-fixture", row, null)).contains("Credentials changed");
        verifyNoInteractions(orgs);
    }

    @Test
    void shouldRejectMismatchedStoredCredentialBeforeCreatingLoginState() {
        var row = credential(PasswordCredentialSupport.encode("different-fixture"));
        when(locks.recordFailure(anyString())).thenReturn(new LoginLockStatusVO());

        assertThat(attempt("submitted-fixture", row, null)).contains("incorrect");
        verify(locks).recordFailure("credential-regression-user");
        verifyNoInteractions(orgs);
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
        return row;
    }

    /**
     * 执行认证并确保这些失败或无机构的场景不会创建任何令牌。
     * @param plaintext 模拟 RSA 解密结果
     * @param row 模拟数据库凭证
     * @param tenant 可选请求租户
     * @return 服务响应消息
     */
    private String attempt(String plaintext, UserCredentialVO row, String tenant) {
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
                String result = service.login(request).getMsg();
                sessions.verifyNoInteractions();
                return result;
            }
        }
    }
}
