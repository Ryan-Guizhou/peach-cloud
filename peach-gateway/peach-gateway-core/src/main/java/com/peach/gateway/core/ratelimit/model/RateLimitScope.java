package com.peach.gateway.core.ratelimit.model;

/**
 * 网关限流维度。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
public enum RateLimitScope {

    GLOBAL,
    IP,
    URI,
    IP_URI;

    public boolean isIpScope() {
        return this == IP || this == IP_URI;
    }

    public boolean isUriScope() {
        return this == URI || this == IP_URI;
    }
}
