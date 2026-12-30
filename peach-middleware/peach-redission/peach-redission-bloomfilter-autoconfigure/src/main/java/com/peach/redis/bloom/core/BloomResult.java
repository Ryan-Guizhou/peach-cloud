package com.peach.redis.bloom.core;

/**
 * 仅已完成全量加载和增量同步的过滤器允许返回确定不存在。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
public enum BloomResult {
    MIGHT_EXIST, DEFINITELY_NOT_EXIST, UNKNOWN
}
