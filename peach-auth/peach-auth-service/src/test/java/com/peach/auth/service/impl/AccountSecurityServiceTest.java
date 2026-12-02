package com.peach.auth.service.impl;

import com.peach.auth.service.support.SecurityAuditService;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.common.PasswordCredentialSupport;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dto.AccountVerificationDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.AccountChallengeDelivery;
import com.peach.auth.service.support.IdentityContactSupport;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.vo.AccountSecurityVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.exception.BusinessException;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 一次性身份验证必须先阻断旧版本，提交后才发布；初始账号不能因缓存缺失永久无法激活。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 00:30
 */
class AccountSecurityServiceTest {

    private final UserDao users = mock(UserDao.class);

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    private final IdentityContactSupport contacts = mock(IdentityContactSupport.class);

    private final LoginPermissionCacheRefresher versions = mock(LoginPermissionCacheRefresher.class);

    private final DistributedLockTemplate locks = mock(DistributedLockTemplate.class);

    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);

    private final LoginLockService loginLocks = mock(LoginLockService.class);

    private final AccountSecurityService service = new AccountSecurityService(users, redis, new ObjectMapper(), contacts,
            mock(AccountChallengeDelivery.class), locks, versions, transactions,
            mock(LoginInitConfigSupport.class), mock(CaptchaService.class), loginLocks,
            mock(SecurityAuditService.class));

    private final AccountVerificationDTO input = new AccountVerificationDTO();

    /**
     * 准备账号安全挑战、凭证及依赖的模拟数据，隔离每次验证场景。
     */
    @BeforeEach
    void setUp() {
        input.setChallengeId("a".repeat(43));
        input.setCode("123456");
        input.setNewPassword("rsa-fixture");
        when(contacts.hmac(anyString())).thenReturn("digest-fixture");
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(locks.call(eq("AUTH_CONTEXT_SWITCH"), anyString(), any())).thenAnswer(call -> {
            Supplier<?> action = call.getArgument(2);
            return action.get();
        });
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clear();
    }

    /**
     * 验证账号激活前恢复缺失的初始版本，且新版本仅在事务提交后发布。
     */
    @Test
    void shouldRecoverAnAbsentInitialAccountVersionBeforeActivatingAndPublishOnlyAfterCommit() throws Exception {
        bind("ACTIVATE", 0L);
        AccountSecurityVO account = account(0L);
        account.setStatus("PENDING");
        when(users.lockSecurityAccount("account-fixture")).thenReturn(account);
        when(versions.prepareUserVersionRecovery("account-fixture", 0L)).thenReturn(true);
        when(users.activateInvitedAccount(eq("account-fixture"), eq(0L), anyString(), anyString())).thenReturn(1);

        try (var sessions = mockStatic(StpUtil.class);
             var rsa = mockStatic(RsaPasswordUtil.class);
             var passwords = mockStatic(PasswordCredentialSupport.class)) {
            rsa.when(() -> RsaPasswordUtil.decrypt("rsa-fixture")).thenReturn("new-password-fixture");
            passwords.when(() -> PasswordCredentialSupport.encode("new-password-fixture")).thenReturn("encoded-fixture");
            service.verify("ACTIVATE", input);
            sessions.verify(() -> StpUtil.logout("account-fixture"));
        }

        var order = inOrder(versions, users, transactions);
        order.verify(users).lockSecurityAccount("account-fixture");
        order.verify(versions).blockUserVersion("account-fixture", 0L);
        order.verify(versions).prepareUserVersionRecovery("account-fixture", 0L);
        order.verify(users).activateInvitedAccount(eq("account-fixture"), eq(0L), eq("encoded-fixture"), anyString());
        order.verify(transactions).commit(any());
        order.verify(versions).publishUserVersion("account-fixture", 1L);
    }

    @Test
    void shouldRejectAnExpiredOrReplayedVerificationWithoutOpeningAnAccountTransaction() {
        assertThatThrownBy(() -> service.verify("ACTIVATE", input)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(users, transactions, locks, versions);
    }

    /**
     * 验证过期账号版本的挑战在阻断或修改账号之前被拒绝。
     */
    @Test
    void shouldRejectAnOldChallengeBeforeBlockingOrChangingAnAccount() throws Exception {
        bind("RECOVER", 2L);
        when(users.lockSecurityAccount("account-fixture")).thenReturn(account(3L));
        assertThatThrownBy(() -> service.verify("RECOVER", input)).isInstanceOf(BusinessException.class);
        verify(versions, never()).blockUserVersion(anyString(), anyLong());
        verify(users, never()).recoverCredential(anyString(), anyString(), anyLong(), anyString(), anyString());
    }

    /**
     * 验证激活并发冲突不会将新授权版本发布为就绪。
     */
    @Test
    void shouldNotPublishAReadyVersionWhenAccountActivationConflicts() throws Exception {
        bind("ACTIVATE", 0L);
        when(users.lockSecurityAccount("account-fixture")).thenReturn(account(0L));
        when(versions.blockUserVersion("account-fixture", 0L)).thenReturn(true);
        try (var sessions = mockStatic(StpUtil.class);
             var rsa = mockStatic(RsaPasswordUtil.class);
             var passwords = mockStatic(PasswordCredentialSupport.class)) {
            rsa.when(() -> RsaPasswordUtil.decrypt("rsa-fixture")).thenReturn("new-password-fixture");
            passwords.when(() -> PasswordCredentialSupport.encode("new-password-fixture")).thenReturn("encoded-fixture");
            assertThatThrownBy(() -> service.verify("ACTIVATE", input)).isInstanceOf(BusinessException.class);
        }
        verify(transactions).rollback(any());
        verify(versions, never()).publishUserVersion(anyString(), anyLong());
    }

    /**
     * 验证绑定其他账号的联系方式挑战不能由当前账号消费。
     */
    @Test
    void shouldRejectAContactChallengeBoundToAnotherAccount() throws Exception {
        bind("CONTACT", 1L);
        UserContext actor = new UserContext();
        actor.setUserId("different-account");
        SecurityContextHolder.set(actor);
        when(users.lockSecurityAccount("account-fixture")).thenReturn(account(1L));
        try (var sessions = mockStatic(StpUtil.class)) {
            sessions.when(StpUtil::getLoginIdDefaultNull).thenReturn("different-account");
            assertThatThrownBy(() -> service.verify("CONTACT", input)).isInstanceOf(BusinessException.class);
        }
        verify(versions, never()).blockUserVersion(anyString(), anyLong());
    }

    /**
     * 构造指定授权版本的内部账号安全投影。
     * @param version 模拟持久账号授权版本
     * @return 测试账号安全投影
     */
    private AccountSecurityVO account(long version) {
        AccountSecurityVO account = new AccountSecurityVO();
        account.setUserId("account-fixture");
        account.setUserCode("account-code-fixture");
        account.setAuthVersion(version);
        account.setEmailVerified(1);
        account.setStatus("ENABLE");
        return account;
    }

    /**
     * 构造绑定特定用途及账号版本的一次性挑战 Redis 响应。
     * @param purpose 待验证的挑战用途
     * @param version 挑战绑定的账号版本
     * @throws Exception 模拟挑战的序列化失败
     */
    @SuppressWarnings("unchecked")
    private void bind(String purpose, long version) throws Exception {
        String value = new ObjectMapper().writeValueAsString(Map.of("userId", "account-fixture", "authVersion", version,
                "purpose", purpose, "type", "EMAIL", "contact", "cipher-fixture", "enableLogin", false,
                "digest", "digest-fixture", "attempts", 0));
        when(redis.execute(any(RedisScript.class), anyList(), eq(purpose), eq("digest-fixture"))).thenReturn(value);
    }
}
