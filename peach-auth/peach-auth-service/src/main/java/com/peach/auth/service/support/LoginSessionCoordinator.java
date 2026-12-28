package com.peach.auth.service.support;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.peach.auth.LoginInfo;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.response.Response;
import io.micrometer.core.instrument.Metrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 同一账号的凭证交接与主动登出共用分布式锁，避免并发修改终端列表。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 17:57
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginSessionCoordinator {
    /**
     * 不区分设备和机构的账号级会话锁。
     */
    private static final String LOCK_PREFIX = "peach:auth:login:";
    private final RedissonClient redisson;

    /**
     * 新凭证在初始化完成前不写入请求、Cookie 或响应，初始化失败时仅撤销新凭证。
     *
     * @param info 已组装的登录身份及授权
     * @param initializePermissions 写入当前机构的权限快照
     * @return 已完成交接的登录结果
     */
    public Response replace(LoginInfo info, Runnable initializePermissions) {
        String userId = info.getUserId();
        RLock lock = redisson.getLock(LOCK_PREFIX + userId);
        try {
            if (!lock.tryLock(5, TimeUnit.SECONDS)) {
                return Response.fail("Login is busy, retry shortly");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Response.fail("Login interrupted");
        }
        try {
            List<String> previous = List.copyOf(StpUtil.getTokenValueListByLoginId(userId));
            // 仅允许锁内暂存新凭证，防止框架在初始化前自动顶替旧端。
            var parameter = new SaLoginParameter().setIsShare(false).setIsConcurrent(true).setMaxLoginCount(-1);
            String token = StpUtil.createLoginSession(userId, parameter);
            try {
                var session = StpUtil.getTokenSessionByToken(token);
                session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, info.getOrgId());
                session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, System.currentTimeMillis());
                initializePermissions.run();
                if (!lock.isHeldByCurrentThread()) {
                    throw new IllegalStateException("Login lock lost");
                }
                for (String old : previous) {
                    StpUtil.replacedByTokenValue(old);
                }
                StpUtil.setTokenValue(token, parameter);
                info.setToken(token);
                Metrics.counter("peach.login.replaced").increment(previous.size());
                log.info("Login completed, userId={}, orgId={}, replaced={}", userId, info.getOrgId(), previous.size());
                return Response.success(info);
            } catch (RuntimeException failure) {
                try {
                    StpUtil.logoutByTokenValue(token);
                } catch (RuntimeException cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 退出只操作发起请求的凭证，延迟到达的旧请求不可移除新终端。
     *
     * @param userId 当前认证用户标识
     */
    public void logout(String userId) {
        String token = StpUtil.getTokenValue();
        RLock lock = redisson.getLock(LOCK_PREFIX + userId);
        try {
            if (!lock.tryLock(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Logout is busy");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Logout interrupted", exception);
        }
        try {
            if (userId.equals(StpUtil.getLoginIdByToken(token))) {
                StpUtil.logoutByTokenValue(token);
            }
        } finally {
            lock.unlock();
        }
    }
}
