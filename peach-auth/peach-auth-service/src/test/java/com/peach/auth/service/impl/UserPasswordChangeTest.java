package com.peach.auth.service.impl;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.common.PasswordCredentialSupport;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.common.util.InstanceLazyLoader;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dto.ChangePasswordDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.auth.vo.UserCredentialVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.constant.SaTokenConstant;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.mock.env.MockEnvironment;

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
 * 修改密码必须验证当前身份及原密码，先阻断全部旧会话再原子更新密码和账号版本。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:10
 */
class UserPasswordChangeTest {

    private final UserDao users = mock(UserDao.class);

    private final LoginLockService loginLocks = mock(LoginLockService.class);

    private final LoginPermissionCacheRefresher versions = mock(LoginPermissionCacheRefresher.class);

    private final DistributedLockTemplate accountLock = mock(DistributedLockTemplate.class);

    private final UserServiceImpl service = new UserServiceImpl(null, users, null, null, null,
            loginLocks, mock(LoginInitConfigSupport.class), null, versions, accountLock,
            new MockEnvironment(), null, mock(TenantOwnerInvitationService.class), mock(PlatformMemberService.class), null, null, null, null);

    private UserCredentialVO credential;

    /**
     * 初始化密码修改所需的账号与模拟依赖。
     */
    @BeforeEach
    void setUp() {
        UserContext context = new UserContext();
        context.setUserId("account-a");
        SecurityContextHolder.set(context);

        UserVO user = new UserVO();
        user.setUserId("account-a");
        user.setUserCode("account-code");
        credential = new UserCredentialVO();
        credential.setUserId("account-a");
        credential.setPassword(PasswordCredentialSupport.encode("previous-fixture"));
        credential.setAuthVersion(4L);
        when(users.selectById("account-a")).thenReturn(user);
        when(users.selectLoginCredential(eq("account-code"), anyString())).thenReturn(credential);
        when(loginLocks.checkLock("account-code")).thenReturn(new LoginLockStatusVO());
        when(versions.isUserVersionCurrent("account-a", 4L)).thenReturn(true);
        when(accountLock.call(eq("AUTH_CONTEXT_SWITCH"), eq("account-a"), any())).thenAnswer(call -> {
            Supplier<?> action = call.getArgument(2);
            return action.get();
        });
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clear();
    }

    /**
     * 验证原密码不正确时拒绝修改且不阻断或写入账号。
     */
    @Test
    void shouldRejectIncorrectCurrentPasswordWithoutBlockingOrWritingAccount() {
        assertThat(attempt("different-fixture", "replacement-fixture")).isFalse();

        verify(loginLocks).recordFailure("account-code");
        verify(versions, never()).blockUserVersion(anyString(), anyLong());
        verify(users, never()).changeCredential(anyString(), anyString(), anyLong(), anyString(), anyString());
    }

    /**
     * 验证无法建立授权版本阻断时拒绝修改密码。
     */
    @Test
    void shouldRejectPasswordChangeWhenVersionBlockCannotBeEstablished() {
        when(versions.blockUserVersion("account-a", 4L)).thenReturn(false);

        assertThat(attempt("previous-fixture", "replacement-fixture")).isFalse();

        verify(users, never()).changeCredential(anyString(), anyString(), anyLong(), anyString(), anyString());
        verify(versions, never()).publishUserVersion(anyString(), anyLong());
    }

    /**
     * 验证密码替换提交后才发布新授权版本。
     */
    @Test
    void shouldPublishNewVersionOnlyAfterCommittedPasswordReplacement() {
        when(versions.blockUserVersion("account-a", 4L)).thenReturn(true);
        when(users.changeCredential(eq("account-a"), eq(credential.getPassword()), eq(4L),
                anyString(), anyString())).thenAnswer(call -> {
            String replacement = call.getArgument(3);
            assertThat(PasswordCredentialSupport.matches("replacement-fixture", replacement, false)).isTrue();
            assertThat(PasswordCredentialSupport.matches("previous-fixture", replacement, false)).isFalse();
            return 1;
        });
        when(versions.publishUserVersion("account-a", 5L)).thenReturn(true);

        assertThat(attempt("previous-fixture", "replacement-fixture")).isTrue();

        var order = inOrder(versions, users);
        order.verify(versions).blockUserVersion("account-a", 4L);
        order.verify(users).changeCredential(eq("account-a"), eq(credential.getPassword()), eq(4L),
                anyString(), anyString());
        order.verify(versions).publishUserVersion("account-a", 5L);
    }

    /**
     * 验证凭据比较更新失败时不解除账号阻断。
     */
    @Test
    void shouldNotReleaseBlockWhenCredentialCompareAndSetFails() {
        when(versions.blockUserVersion("account-a", 4L)).thenReturn(true);

        assertThat(attempt("previous-fixture", "replacement-fixture")).isFalse();

        verify(users).changeCredential(eq("account-a"), eq(credential.getPassword()), eq(4L),
                anyString(), anyString());
        verify(versions, never()).publishUserVersion(anyString(), anyLong());
    }

    /**
     * 模拟RSA解密与已验证令牌，执行真实密码哈希及变更流程。
     * @param oldPassword 本次提交的原密码
     * @param newPassword 本次提交的新密码
     * @return 是否成功
     */
    private boolean attempt(String oldPassword, String newPassword) {
        ChangePasswordDTO input = new ChangePasswordDTO();
        input.setOldPassword("old-cipher-fixture");
        input.setNewPassword("new-cipher-fixture");
        SaSession session = mock(SaSession.class);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION)).thenReturn("4");

        try (var loader = mockStatic(InstanceLazyLoader.class)) {
            loader.when(() -> InstanceLazyLoader.getInstance(RedissonClient.class))
                    .thenReturn(mock(RedissonClient.class));

            try (var rsa = mockStatic(RsaPasswordUtil.class);
                 var tokens = mockStatic(StpUtil.class)) {
                rsa.when(() -> RsaPasswordUtil.decrypt(input.getOldPassword())).thenReturn(oldPassword);
                rsa.when(() -> RsaPasswordUtil.decrypt(input.getNewPassword())).thenReturn(newPassword);
                tokens.when(StpUtil::getLoginIdDefaultNull).thenReturn("account-a");
                tokens.when(StpUtil::getTokenSession).thenReturn(session);

                boolean result = service.changePassword(input).isSuccess();
                if (result) {
                    tokens.verify(() -> StpUtil.logout("account-a"));
                }
                return result;
            }
        }
    }
}
