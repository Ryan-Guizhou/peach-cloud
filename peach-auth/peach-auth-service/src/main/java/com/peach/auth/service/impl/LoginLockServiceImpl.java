package com.peach.auth.service.impl;

import com.peach.auth.service.LoginLockService;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * 基于 Redis Lua 的登录失败锁定实现。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 18:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class LoginLockServiceImpl implements LoginLockService {

    /**
     * 登录失败锁定记录的 Redis 键前缀。
     */
    private static final String KEY_PREFIX = "peach:auth:login:lock:";

    /**
     * 开始临时锁定的连续失败次数。
     */
    private static final int LOCK_THRESHOLD = 5;

    /**
     * 转为永久锁定的连续失败次数。
     */
    private static final int PERMANENT_THRESHOLD = 10;

    /**
     * 第一次临时锁定的秒数。
     */
    private static final int INITIAL_LOCK_SECONDS = 30 * 60;

    /**
     * 查询账号是否处于临时或永久锁定的 Lua 脚本。
     */
    private static final String CHECK_LOCK_LUA = """
            local permanent = redis.call('HGET', KEYS[1], 'permanent')
            if permanent == '1' then
              local failCount = redis.call('HGET', KEYS[1], 'failCount') or '0'
              return {'LOCKED', 'PERMANENT', '0', failCount}
            end
            local lockUntil = tonumber(redis.call('HGET', KEYS[1], 'lockUntil') or '0')
            local now = tonumber(ARGV[1])
            if lockUntil > now then
              local failCount = redis.call('HGET', KEYS[1], 'failCount') or '0'
              return {'LOCKED', 'TEMPORARY', tostring(lockUntil), failCount}
            end
            return {'OK'}
            """;

    /**
     * 记录登录失败并计算锁定截止时间的 Lua 脚本。
     */
    private static final String RECORD_FAILURE_LUA = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local initialLockSec = tonumber(ARGV[2])
            local lockThreshold = tonumber(ARGV[3])
            local permanentThreshold = tonumber(ARGV[4])
            local failCount = tonumber(redis.call('HGET', key, 'failCount') or '0') + 1
            redis.call('HSET', key, 'failCount', failCount)
            if failCount >= permanentThreshold then
              redis.call('HSET', key, 'permanent', '1')
              redis.call('HDEL', key, 'lockUntil')
              redis.call('PERSIST', key)
              return {failCount, -1, 1}
            end
            if failCount >= lockThreshold then
              local exponent = failCount - lockThreshold
              local lockSec = initialLockSec * (2 ^ exponent)
              local lockUntil = now + lockSec * 1000
              redis.call('HSET', key, 'lockUntil', lockUntil)
              redis.call('EXPIRE', key, lockSec + 86400)
              return {failCount, lockUntil, 0}
            end
            redis.call('EXPIRE', key, 86400)
            return {failCount, 0, 0}
            """;

    /**
     * 查询锁定状态的 Redis 脚本。
     */
    private static final DefaultRedisScript<List> CHECK_LOCK_SCRIPT = new DefaultRedisScript<>(CHECK_LOCK_LUA, List.class);

    /**
     * 记录登录失败的 Redis 脚本。
     */
    private static final DefaultRedisScript<List> RECORD_FAILURE_SCRIPT =
            new DefaultRedisScript<>(RECORD_FAILURE_LUA, List.class);

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public LoginLockStatusVO checkLock(String account) {
        LoginLockStatusVO status = new LoginLockStatusVO();
        if (StringUtil.isBlank(account)) {
            throw new IllegalArgumentException("Login account is required");
        }
        List<?> result = stringRedisTemplate.execute(
                CHECK_LOCK_SCRIPT,
                List.of(buildKey(account)),
                String.valueOf(System.currentTimeMillis()));
        populateStatus(status, result, false);
        return status;
    }

    @Override
    public LoginLockStatusVO recordFailure(String account) {
        LoginLockStatusVO status = new LoginLockStatusVO();
        if (StringUtil.isBlank(account)) {
            throw new IllegalArgumentException("Login account is required");
        }
        List<?> result = stringRedisTemplate.execute(
                RECORD_FAILURE_SCRIPT,
                List.of(buildKey(account)),
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(INITIAL_LOCK_SECONDS),
                String.valueOf(LOCK_THRESHOLD),
                String.valueOf(PERMANENT_THRESHOLD));
        populateStatus(status, result, true);
        return status;
    }

    @Override
    public void clearOnSuccess(String account) {
        if (StringUtil.isNotBlank(account)) {
            stringRedisTemplate.delete(buildKey(account));
        }
    }

    /**
     * 解析明确的Redis脚本返回协议。未知结果属于基础设施故障，不允许继续认证。
     * @param status 待返回的锁定状态
     * @param result Redis脚本结果
     * @param afterFailure 是否为登记失败的结果
     */
    private void populateStatus(LoginLockStatusVO status, List<?> result, boolean afterFailure) {
        if (result == null || result.isEmpty()) {
            throw new IllegalStateException("Login lock status is unavailable");
        }

        if (!afterFailure) {
            if (result.size() == 1 && "OK".equals(result.get(0))) {
                return;
            }
            if (result.size() != 4 || !"LOCKED".equals(result.get(0))) {
                throw new IllegalStateException("Invalid login lock status");
            }

            String lockType = String.valueOf(result.get(1));
            if ("PERMANENT".equals(lockType)) {
                status.setLocked(true);
                status.setPermanent(true);
                status.setFailCount(PERMANENT_THRESHOLD);
                return;
            }
            if (!"TEMPORARY".equals(lockType)) {
                throw new IllegalStateException("Invalid login lock type");
            }

            long lockUntil = Long.parseLong(String.valueOf(result.get(2)));
            int failCount = Integer.parseInt(String.valueOf(result.get(3)));
            if (lockUntil <= 0 || failCount < LOCK_THRESHOLD || failCount >= PERMANENT_THRESHOLD) {
                throw new IllegalStateException("Invalid temporary login lock");
            }
            status.setFailCount(failCount);
            applyTemporaryLock(status, lockUntil);
            return;
        }

        if (result.size() != 3) {
            throw new IllegalStateException("Invalid login failure result");
        }
        int failCount = Integer.parseInt(String.valueOf(result.get(0)));
        long lockUntil = Long.parseLong(String.valueOf(result.get(1)));
        int permanentFlag = Integer.parseInt(String.valueOf(result.get(2)));
        if (failCount <= 0 || (permanentFlag != 0 && permanentFlag != 1)) {
            throw new IllegalStateException("Invalid login failure status");
        }

        status.setFailCount(failCount);
        if (permanentFlag == 1) {
            if (failCount < PERMANENT_THRESHOLD || lockUntil != -1) {
                throw new IllegalStateException("Invalid permanent login lock");
            }
            status.setLocked(true);
            status.setPermanent(true);
            return;
        }

        if (failCount >= PERMANENT_THRESHOLD || (failCount < LOCK_THRESHOLD && lockUntil != 0)
                || (failCount >= LOCK_THRESHOLD && lockUntil <= 0)) {
            throw new IllegalStateException("Invalid login failure lock");
        }
        if (lockUntil > 0) {
            applyTemporaryLock(status, lockUntil);
        }
    }

    /**
     * 设置已验证的临时锁定截止时间。
     * @param status 锁定状态
     * @param lockUntil 截止毫秒时间戳
     */
    private void applyTemporaryLock(LoginLockStatusVO status, long lockUntil) {
        status.setLocked(true);
        status.setLockUntilEpochMs(lockUntil);
        status.setRemainingLockSeconds(Math.max(0L, (lockUntil - System.currentTimeMillis()) / 1000L));
    }

    /**
     * 构造与进程默认语言环境无关的账号锁键。
     * @param account 登录账号
     * @return Redis键
     */
    private String buildKey(String account) {
        return KEY_PREFIX + sha256(StringUtil.trim(account).toLowerCase(Locale.ROOT));
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
