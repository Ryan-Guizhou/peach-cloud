package com.peach.auth.service.support;

import cn.dev33.satoken.context.mock.SaTokenContextMockUtil;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.LoginInfo;
import com.peach.auth.dto.LoginDTO;
import com.peach.redis.tool.RedisDao;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.redisson.Redisson;
import org.redisson.config.Config;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 使用 Sa-Token 的内存会话与模拟请求上下文验证交接和回滚。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 17:57
 */
class LoginSessionCoordinatorTest {
    /**
     * 验证初始化失败保留原凭证，成功替换后旧端退出不影响新端。
     */
    @Test
    void replacesOnlyAfterInitializationAndIgnoresLateLogout() throws InterruptedException {
        String user = UUID.randomUUID().toString();
        var client = mock(RedissonClient.class);
        var lock = mock(RLock.class);
        when(client.getLock("peach:auth:login:" + user)).thenReturn(lock);
        when(lock.tryLock(5, TimeUnit.SECONDS)).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        var redis = mock(RedisDao.class);
        Map<String, Object> confirmations = new ConcurrentHashMap<>();
        when(redis.vSetIfAbsent(anyString(), any(), any(java.time.Duration.class))).thenAnswer(call ->
                confirmations.putIfAbsent(call.getArgument(0), call.getArgument(1)) == null);
        when(redis.vGetAndDelete(anyString())).thenAnswer(call -> confirmations.remove(call.getArgument(0)));
        var coordinator = new LoginSessionCoordinator(client, redis);
        var request = new LoginDTO();
        SaTokenContextMockUtil.setMockContext();
        try {
            LoginInfo first = identity(user, "first");
            assertTrue(coordinator.replace(request, null, first, () -> {}).isSuccess());
            assertEquals(user, StpUtil.getLoginIdByToken(first.getToken()));
            LoginInfo next = identity(user, "second");
            String proof = confirm(coordinator, request, next);
            assertThrows(IllegalStateException.class, () -> coordinator.replace(request, proof, next, () -> {
                throw new IllegalStateException("Initialization failed");
            }));
            assertEquals(List.of(first.getToken()), StpUtil.getTokenValueListByLoginId(user));
            assertTrue(coordinator.replace(request, confirm(coordinator, request, next), next, () -> {}).isSuccess());
            assertNotEquals(first.getToken(), next.getToken());
            assertNull(StpUtil.getLoginIdByToken(first.getToken()));
            assertEquals(NotLoginException.BE_REPLACED,
                    StpUtil.getStpLogic().getLoginIdNotHandle(first.getToken()));
            assertEquals(List.of(next.getToken()), StpUtil.getTokenValueListByLoginId(user));
            StpUtil.setTokenValueToStorage(first.getToken());
            coordinator.logout(user);
            assertEquals(user, StpUtil.getLoginIdByToken(next.getToken()));
            verify(lock, times(6)).unlock();
        } finally {
            StpUtil.logout(user);
            SaTokenContextMockUtil.clearContext();
        }
    }

    /**
     * 两个独立的 Redis 客户端竞争同一账号，Sa-Token 使用测试进程共享的会话库。
     */
    @Test
    @EnabledIfEnvironmentVariable(named = "PEACH_LOGIN_TEST_REDIS", matches = "redis://127[.]0[.]0[.]1:[0-9]+")
    void concurrentReplacementsLeaveOneTerminal() throws Exception {
        String user = UUID.randomUUID().toString();
        Config config = new Config();
        config.useSingleServer().setAddress(System.getenv("PEACH_LOGIN_TEST_REDIS"));
        RedissonClient first = Redisson.create(config);
        try {
            RedissonClient second = Redisson.create(config);
            try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
                var start = new CountDownLatch(1);
                List<Future<Boolean>> results = new ArrayList<>();
                for (int i = 0; i < 8; i++) {
                    var service = new LoginSessionCoordinator(i % 2 == 0 ? first : second, mock(RedisDao.class));
                    var info = identity(user, "org-" + i);
                    results.add(pool.submit(() -> {
                        SaTokenContextMockUtil.setMockContext();
                        try {
                            start.await();
                            return service.replace(new LoginDTO(), null, info, () -> {}).isSuccess();
                        } finally {
                            SaTokenContextMockUtil.clearContext();
                        }
                    }));
                }
                start.countDown();
                int successes = 0;
                for (var result : results) {
                    if (result.get(15, TimeUnit.SECONDS)) successes++;
                }
                assertEquals(1, successes);
                assertEquals(1, StpUtil.getTokenValueListByLoginId(user).size());
            } finally {
                second.shutdown();
            }
        } finally {
            first.shutdown();
            SaTokenContextMockUtil.setMockContext();
            try {
                StpUtil.logout(user);
            } finally {
                SaTokenContextMockUtil.clearContext();
            }
        }
    }

    private String confirm(LoginSessionCoordinator coordinator, LoginDTO request, LoginInfo next) {
        var response = coordinator.replace(request, null, next, () -> fail("Confirmation required"));
        assertEquals(LoginSessionCoordinator.CONFIRM_REQUIRED, response.getCode());
        request.setConfirmationId((String) ((Map<?, ?>) response.getData()).get("confirmationId"));
        String proof = coordinator.consumeConfirmation(request);
        assertNotNull(proof);
        return proof;
    }

    /**
     * 构造同一用户的不同机构上下文。
     */
    private LoginInfo identity(String user, String org) {
        LoginInfo info = new LoginInfo();
        info.setUserId(user);
        info.setOrgId(org);
        return info;
    }
}
