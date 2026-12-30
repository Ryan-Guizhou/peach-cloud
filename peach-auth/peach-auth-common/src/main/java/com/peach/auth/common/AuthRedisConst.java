package com.peach.auth.common;

import java.time.Duration;

/**
 * 认证缓存键、登录锁定策略与 Lua 返回标识。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29
 */
public final class AuthRedisConst {

    private AuthRedisConst() {
    }

    public static final String LOGIN_LOCK_PREFIX = "peach:auth:login:lock:";
    public static final String USER_LOCK_PREFIX = LOGIN_LOCK_PREFIX + "user:";
    public static final String SESSION_LOCK_PREFIX = "peach:auth:login:";
    public static final String LOGIN_CONFIRM_PREFIX = "peach:auth:login:confirm:";
    public static final Duration LOGIN_CONFIRM_TTL = Duration.ofSeconds(60);
    public static final int SESSION_LOCK_WAIT_SECONDS = 5;
    public static final int LOCK_THRESHOLD = 5;
    public static final int PERMANENT_THRESHOLD = 10;
    public static final long INITIAL_LOCK_SECONDS = Duration.ofMinutes(30).toSeconds();
    public static final String LOCKED = "LOCKED";
    public static final String PERMANENT = "PERMANENT";
    public static final String INITIAL_CONTEXT_VERSION = "1";
}
