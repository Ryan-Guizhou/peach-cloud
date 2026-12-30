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
    public static final int LOCK_THRESHOLD = 5;
    public static final int PERMANENT_THRESHOLD = 10;
    public static final long INITIAL_LOCK_SECONDS = Duration.ofMinutes(30).toSeconds();
    public static final String LOCKED = "LOCKED";
    public static final String PERMANENT = "PERMANENT";
    public static final String NAVIGATION_REVISION = "peach:auth:navigation:revision";
    public static final Duration NAVIGATION_LIFETIME = Duration.ofHours(1);
    public static final long VERSION_REUSE_NANOS = Duration.ofMillis(100).toNanos();
    public static final String INITIAL_CONTEXT_VERSION = "1";
}
