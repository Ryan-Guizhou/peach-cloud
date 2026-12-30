package com.peach.auth.service.impl;

import com.peach.auth.common.AuthRedisConst;
import com.peach.common.constant.PubCommonConst;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import com.peach.redis.tool.RedisDao;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis Lua 的登录失败锁定实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 18:00
 */
@Service
@RequiredArgsConstructor
public class LoginLockServiceImpl implements LoginLockService {

    private final RedisDao redis;

    @Override
    public LoginLockStatusVO checkLock(String account) {
        LoginLockStatusVO status = new LoginLockStatusVO();
        if (StringUtil.isBlank(account)) {
            return status;
        }
        List<?> result = redis.execute(
                RedisDao.CHECK_LOCK,
                List.of(buildKey(account)),
                String.valueOf(System.currentTimeMillis()));
        populateStatus(status, result, false);
        return status;
    }

    @Override
    public LoginLockStatusVO recordFailure(String account) {
        LoginLockStatusVO status = new LoginLockStatusVO();
        if (StringUtil.isBlank(account)) {
            return status;
        }
        List<?> result = redis.execute(
                RedisDao.RECORD_FAILURE,
                List.of(buildKey(account)),
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(AuthRedisConst.INITIAL_LOCK_SECONDS),
                String.valueOf(AuthRedisConst.LOCK_THRESHOLD),
                String.valueOf(AuthRedisConst.PERMANENT_THRESHOLD));
        populateStatus(status, result, true);
        return status;
    }

    @Override
    public void clearOnSuccess(String account) {
        if (StringUtil.isNotBlank(account)) {
            redis.delete(buildKey(account));
        }
    }

    /**
     * 根据失败次数及锁定期限填充账号状态。
     *
     * @param status 当前状态
     * @param result 执行结果
     * @param afterFailure 是否刚发生失败
     */
    private void populateStatus(LoginLockStatusVO status, List<?> result, boolean afterFailure) {
        if (result == null || result.isEmpty()) {
            return;
        }
        if (AuthRedisConst.LOCKED.equals(String.valueOf(result.get(0)))) {
            status.setLocked(true);
            if (AuthRedisConst.PERMANENT.equals(String.valueOf(result.get(1)))) {
                status.setPermanent(true);
                status.setFailCount(AuthRedisConst.PERMANENT_THRESHOLD);
            } else {
                long lockUntil = Long.parseLong(String.valueOf(result.get(2)));
                status.setLockUntilEpochMs(lockUntil);
                status.setRemainingLockSeconds(Math.max(0L, TimeUnit.MILLISECONDS.toSeconds(lockUntil - System.currentTimeMillis())));
                if (result.size() > 3) {
                    status.setFailCount(Integer.parseInt(String.valueOf(result.get(3))));
                }
            }
            return;
        }
        if (afterFailure && result.size() >= 3) {
            status.setFailCount(Integer.parseInt(String.valueOf(result.get(0))));
            int permanentFlag = Integer.parseInt(String.valueOf(result.get(2)));
            if (permanentFlag == 1) {
                status.setLocked(true);
                status.setPermanent(true);
                return;
            }
            long lockUntil = Long.parseLong(String.valueOf(result.get(1)));
            if (lockUntil > 0) {
                status.setLocked(true);
                status.setLockUntilEpochMs(lockUntil);
                status.setRemainingLockSeconds(Math.max(0L, TimeUnit.MILLISECONDS.toSeconds(lockUntil - System.currentTimeMillis())));
            }
        }
    }

    private String buildKey(String account) {
        return AuthRedisConst.LOGIN_LOCK_PREFIX + sha256(StringUtil.trim(account).toLowerCase());
    }

    /**
     * 生成登录锁定逻辑使用的 SHA-256 摘要。
     *
     * @param value 待处理的值
     * @return 十六进制摘要
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance(PubCommonConst.DIGEST_SHA256);
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
