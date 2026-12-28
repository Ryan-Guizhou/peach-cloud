package com.peach.auth.service.support;

/**
 * 后台清理支持的日志类型白名单，不允许拼接任意表名。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 16:00
 */
public enum LogRetentionType {
    OPERATION,
    AUTHORIZATION,
    LOGIN
}
