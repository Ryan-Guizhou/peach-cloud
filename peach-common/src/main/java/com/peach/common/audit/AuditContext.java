package com.peach.common.audit;

import com.peach.common.util.StringUtil;

import java.util.Optional;

/**
 * 审计上下文访问入口，避免 peach-common 直接依赖具体安全实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 16:13
 */
public final class AuditContext {

    private static volatile AuditContextProvider provider;

    private AuditContext() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 注册审计上下文 Provider，通常由 Sa-Token 自动配置完成。
     *
     * @param auditProvider Provider 实现
     */
    public static void register(AuditContextProvider auditProvider) {
        if (auditProvider == null) {
            throw new IllegalArgumentException("auditProvider must not be null");
        }
        provider = auditProvider;
    }

    public static Optional<String> currentUserId() {
        return optionalValue(provider == null ? null : provider.currentUserId());
    }

    public static Optional<String> currentTenantId() {
        return optionalValue(provider == null ? null : provider.currentTenantId());
    }

    public static Optional<String> currentOrgId() {
        return optionalValue(provider == null ? null : provider.currentOrgId());
    }

    public static String requireTenantId() {
        return currentTenantId().orElseThrow(() -> new IllegalStateException("Current tenant context is missing"));
    }

    public static String requireOrgId() {
        return currentOrgId().orElseThrow(() -> new IllegalStateException("Current organization context is missing"));
    }

    static void clear() {
        provider = null;
    }

    /**
     * 空白字符串视为缺失，其余去掉首尾空白后放进 Optional。
     *
     * @param value 原始值
     * @return 处理结果
     */
    private static Optional<String> optionalValue(String value) {
        if (StringUtil.isBlank(value)) {
            return Optional.empty();
        }
        return Optional.of(value.trim());
    }
}
