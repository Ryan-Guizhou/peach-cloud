package com.peach.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.common.util.InstanceLazyLoader;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.auth.vo.UserVO;
import com.peach.auth.vo.UserOrgVO;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;

import java.nio.charset.StandardCharsets;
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
 * 验证登录使用本次解密的密码，查询未命中或凭证不精确匹配时停止创建会话。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 13:45
 */
class UserServiceImplCredentialTest {

    private final UserDao users = mock(UserDao.class);
    private final UserOrgDao orgs = mock(UserOrgDao.class);
    private final LoginLockService locks = mock(LoginLockService.class);
    private final UserServiceImpl service = new UserServiceImpl(null, users, orgs, null, null,
            locks, mock(LoginInitConfigSupport.class), null, null, null);

    /**
     * 精确匹配的凭证继续检查机构绑定；无绑定仍拒绝创建会话，不误计为密码失败。
     */
    @Test
    void shouldContinueToMembershipChecksForMatchingCredentials() {
        var request = request();
        var row = new UserVO();
        row.setUserId("credential-regression-id");
        row.setPassword(Base64.getEncoder().encodeToString("matching-fixture".getBytes(StandardCharsets.UTF_8)));
        when(locks.checkLock(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(users.login(eq(request.getUsername()), anyString())).thenReturn(row);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of());

        try (var loader = mockStatic(InstanceLazyLoader.class)) {
            loader.when(() -> InstanceLazyLoader.getInstance(RedissonClient.class))
                    .thenReturn(mock(RedissonClient.class));
            try (var rsa = mockStatic(RsaPasswordUtil.class);
                 var sessions = mockStatic(StpUtil.class)) {
                rsa.when(() -> RsaPasswordUtil.decrypt(request.getPassword())).thenReturn("matching-fixture");
                assertThat(service.login(request).getMsg()).contains("not bound");
                sessions.verifyNoInteractions();
            }
        }
        verify(locks).clearOnSuccess(request.getUsername());
        verify(locks, never()).recordFailure(request.getUsername());
        verify(orgs).selectByUserId(row.getUserId());
    }

    @Test
    void shouldRejectExplicitContextThatIsNotAmongUserBindings() {
        var request = request();
        request.setTenantId("requested-tenant");
        request.setOrgId("requested-org");
        var row = new UserVO();
        row.setUserId("context-regression-id");
        row.setPassword(Base64.getEncoder().encodeToString("context-fixture".getBytes(StandardCharsets.UTF_8)));
        var binding = new UserOrgVO();
        binding.setTenantId("other-tenant");
        binding.setOrgId("other-org");
        when(locks.checkLock(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(users.login(eq(request.getUsername()), anyString())).thenReturn(row);
        when(orgs.selectByUserId(row.getUserId())).thenReturn(List.of(binding));

        try (var loader = mockStatic(InstanceLazyLoader.class)) {
            loader.when(() -> InstanceLazyLoader.getInstance(RedissonClient.class))
                    .thenReturn(mock(RedissonClient.class));

            try (var rsa = mockStatic(RsaPasswordUtil.class);
                 var sessions = mockStatic(StpUtil.class)) {
                rsa.when(() -> RsaPasswordUtil.decrypt(request.getPassword())).thenReturn("context-fixture");
                assertThat(service.login(request).getMsg()).contains("No matching tenant or organization");
                sessions.verifyNoInteractions();
            }
        }

        verify(locks).clearOnSuccess(request.getUsername());
        verify(locks, never()).recordFailure(request.getUsername());
    }

    /**
     * 自助注册尚未实现持久化时必须明确失败，不可返回虚假的注册成功。
     */
    @Test
    void shouldRejectUnavailableSelfRegistration() {
        assertThat(service.register(new RegisterDTO()).isSuccess()).isFalse();
        verifyNoInteractions(users, orgs, locks);
    }

    /**
     * 用含前后空格及非 ASCII 字符的明文，检测截断、修剪和字符集改写。
     */
    @Test
    void shouldLookUpEachSubmittedPasswordInTheExistingStorageFormat() {
        var request = request();
        var plaintext = " 账户测试-42 ";
        var encoded = Base64.getEncoder().encodeToString(plaintext.getBytes(StandardCharsets.UTF_8));
        when(locks.checkLock(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(locks.recordFailure(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(users.login(eq(request.getUsername()), anyString())).thenAnswer(invocation -> {
            assertThat(encoded.equals(invocation.getArgument(1)))
                    .as("DAO should receive a Base64 encoding of the exact decrypted UTF-8 bytes")
                    .isTrue();
            return null;
        });

        try (var loader = mockStatic(InstanceLazyLoader.class)) {
            loader.when(() -> InstanceLazyLoader.getInstance(RedissonClient.class))
                    .thenReturn(mock(RedissonClient.class));
            try (var rsa = mockStatic(RsaPasswordUtil.class);
                 var sessions = mockStatic(StpUtil.class)) {
                rsa.when(() -> RsaPasswordUtil.decrypt(request.getPassword())).thenReturn(plaintext);
                assertThat(service.login(request).isSuccess()).isFalse();
                sessions.verifyNoInteractions();
            }
        }
        verify(locks).recordFailure(request.getUsername());
        verifyNoInteractions(orgs);
    }

    /**
     * 模拟数据库在宽松比较下返回候选用户，确认不清除失败次数、不查询机构、不创建令牌。
     */
    @Test
    void shouldRejectMismatchedStoredCredentialBeforeCreatingLoginState() {
        var request = request();
        var row = new UserVO();
        row.setPassword(Base64.getEncoder().encodeToString("different-fixture".getBytes(StandardCharsets.UTF_8)));
        when(locks.checkLock(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(locks.recordFailure(request.getUsername())).thenReturn(new LoginLockStatusVO());
        when(users.login(eq(request.getUsername()), anyString())).thenReturn(row);

        try (var loader = mockStatic(InstanceLazyLoader.class)) {
            loader.when(() -> InstanceLazyLoader.getInstance(RedissonClient.class))
                    .thenReturn(mock(RedissonClient.class));
            try (var rsa = mockStatic(RsaPasswordUtil.class);
                 var sessions = mockStatic(StpUtil.class)) {
                rsa.when(() -> RsaPasswordUtil.decrypt(request.getPassword())).thenReturn("submitted-fixture");
                assertThat(service.login(request).isSuccess()).isFalse();
                sessions.verifyNoInteractions();
            }
        }
        verify(locks).recordFailure(request.getUsername());
        verify(locks, never()).clearOnSuccess(request.getUsername());
        verifyNoInteractions(orgs);
    }

    /**
     * 构造包含非空传输密文的登录请求；解密输入由各测试设置。
     *
     * @return 登录请求
     */
    private LoginDTO request() {
        var request = new LoginDTO();
        request.setUsername("credential-regression-user");
        request.setPassword("ciphertext-fixture");
        return request;
    }
}
