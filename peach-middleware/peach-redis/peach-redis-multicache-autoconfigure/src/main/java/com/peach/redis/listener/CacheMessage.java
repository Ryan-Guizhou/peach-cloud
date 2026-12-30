package com.peach.redis.listener;

/**
 * 仅传输范围摘要和可选键摘要。键为空时清理整个范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
public record CacheMessage(String scope, String key) {
    public CacheMessage {
        if (scope == null || !scope.matches("[a-f0-9]{64}") || key != null && !key.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid cache invalidation digest");
        }
    }
}
