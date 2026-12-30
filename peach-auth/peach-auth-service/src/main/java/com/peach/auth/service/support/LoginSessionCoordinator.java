package com.peach.auth.service.support;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.peach.auth.LoginInfo;
import com.peach.auth.common.AuthRedisConst;
import com.peach.auth.dto.LoginDTO;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.Response;
import com.peach.common.util.Md5Util;
import com.peach.redis.tool.RedisDao;
import com.peach.redission.common.OwnedLock;
import io.micrometer.core.instrument.Metrics;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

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
@Validated
public class LoginSessionCoordinator {
    public static final String CONFIRM_REQUIRED = "LOGIN_CONFIRM_REQUIRED";
    public static final String CONFIRM_EXPIRED = "LOGIN_CONFIRM_EXPIRED";
    private final RedissonClient redisson;
    private final RedisDao redis;

    /**
     * 确认凭证仅允许同一份已验证的登录请求使用一次。Redis 不存储密码、验证码或会话令牌。
     */
    public String consumeConfirmation(LoginDTO request) {
        Object proof = redis.vGetAndDelete(confirmationKey(request, request.getConfirmationId()));
        return proof instanceof String value ? value : null;
    }

    /** 原会话已结束或凭证过期时，重新验证登录身份。 */
    public static Response expiredConfirmation() {
        LoginAuditContext.reason(CONFIRM_EXPIRED);
        return Response.businessResponse(CONFIRM_EXPIRED, "Login confirmation expired");
    }

    private String confirmationKey(LoginDTO request, String id) {
        String binding = String.join(":", id, digest(request.getUsername()), digest(request.getPassword()),
                digest(request.getOrgId()), digest(request.getClientUid()), digest(request.getCaptchaVerification()));
        return AuthRedisConst.LOGIN_CONFIRM_PREFIX + Md5Util.sha256Hex(binding);
    }

    private static String digest(String value) {
        return value == null ? "-" : Md5Util.sha256Hex(value);
    }

    private Response requestConfirmation(LoginDTO request, String proof) {
        String id = UUID.randomUUID().toString().replace("-", "");
        if (!redis.vSetIfAbsent(confirmationKey(request, id), proof, AuthRedisConst.LOGIN_CONFIRM_TTL)) {
            return Response.fail("Login confirmation unavailable");
        }
        LoginAuditContext.reason(CONFIRM_REQUIRED);
        Response response = Response.businessResponse(CONFIRM_REQUIRED, "Another session is active");
        response.setData(Map.of("confirmationId", id));
        return response;
    }

    /**
     * 新凭证在初始化完成前不写入请求、Cookie 或响应，初始化失败时仅撤销新凭证。
     *
     * @param request 已核验的登录请求
     * @param proof 首次请求为空，确认时由服务端原子取出
     * @param info 已组装的登录身份及授权
     * @param initializePermissions 写入当前机构的权限快照
     * @return 已完成交接的登录结果
     */
    public Response replace(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) LoginDTO request, String proof,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) LoginInfo info,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) Runnable initializePermissions) {
        String userId = info.getUserId();
        try (var lock = new OwnedLock(redisson.getLock(AuthRedisConst.SESSION_LOCK_PREFIX + userId),
                AuthRedisConst.SESSION_LOCK_WAIT_SECONDS)) {
            if (!lock.acquired()) {
                return Response.fail("Login is busy, retry shortly");
            }
            List<String> previous = StpUtil.getTokenValueListByLoginId(userId).stream()
                    .filter(token -> userId.equals(StpUtil.getLoginIdByToken(token))).sorted().toList();
            if (proof != null && previous.isEmpty()) {
                return expiredConfirmation();
            }
            if (!previous.isEmpty()) {
                String expected = digest(userId) + ":" + digest(info.getOrgId()) + ":"
                        + digest(String.join(":", previous.stream().map(LoginSessionCoordinator::digest).toList()));
                if (!expected.equals(proof)) {
                    return requestConfirmation(request, expected);
                }
            }
            // 仅允许锁内暂存新凭证，防止框架在初始化前自动顶替旧端。
            var parameter = new SaLoginParameter().setIsShare(false).setIsConcurrent(true).setMaxLoginCount(-1);
            String token = StpUtil.createLoginSession(userId, parameter);
            try {
                var session = StpUtil.getTokenSessionByToken(token);
                session.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, info.getOrgId());
                session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, System.currentTimeMillis());
                initializePermissions.run();
                if (!lock.held()) {
                    throw new IllegalStateException("Login lock lost");
                }
                for (String old : previous) {
                    var logic = StpUtil.getStpLogic();
                    logic.replacedByTokenValue(old, logic.createSaLogoutParameter().setIsKeepTokenSession(false));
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
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Response.fail("Login interrupted");
        }
    }

    /**
     * 机构切换与登录交接串行执行，禁止旧请求覆盖新终端的权限快照。
     */
    public Response switchContext(String userId, Supplier<Response> change) {
        String token = StpUtil.getTokenValue();
        try (var lock = new OwnedLock(redisson.getLock(AuthRedisConst.SESSION_LOCK_PREFIX + userId),
                AuthRedisConst.SESSION_LOCK_WAIT_SECONDS)) {
            if (!lock.acquired()) {
                return Response.fail("Login is busy, retry shortly");
            }
            if (!userId.equals(StpUtil.getLoginIdByToken(token))) {
                return Response.fail("Session replaced");
            }
            return change.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Response.fail("Login interrupted");
        }
    }

    /**
     * 退出只操作发起请求的凭证，延迟到达的旧请求不可移除新终端。
     *
     * @param userId 当前认证用户标识
     */
    public void logout(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId) {
        String token = StpUtil.getTokenValue();
        try (var lock = new OwnedLock(redisson.getLock(AuthRedisConst.SESSION_LOCK_PREFIX + userId),
                AuthRedisConst.SESSION_LOCK_WAIT_SECONDS)) {
            if (!lock.acquired()) {
                throw new IllegalStateException("Logout is busy");
            }
            if (userId.equals(StpUtil.getLoginIdByToken(token))) {
                StpUtil.logoutByTokenValue(token);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Logout interrupted", exception);
        }
    }
}
