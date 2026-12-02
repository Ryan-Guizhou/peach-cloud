package com.peach.satoken.internal;

/**
 * 已验证服务请求的最小上下文，不伪装为平台或租户管理员。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public final class TrustedServiceContext {

    /** 保存当前线程已验签的内部服务调用身份。 */
    private static final ThreadLocal<Identity> CURRENT = new ThreadLocal<>();

    private TrustedServiceContext() {
        throw new IllegalStateException("Utility class");
    }

    static void set(Identity identity) {
        CURRENT.set(identity);
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static boolean isVerified() {
        return CURRENT.get() != null;
    }

    /** 校验端点的专用动作和真实目标租户。 */
    public static void requireAction(String action, String tenantId) {
        Identity identity = CURRENT.get();
        if (identity == null || !identity.action().equals(action) || !identity.tenantId().equals(tenantId)) {
            throw new SecurityException("Trusted service action denied");
        }
    }

    /**
     * 已验签的服务调用，不包含秘密。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 20:00
     */
    record Identity(String caller, String audience, String action, String tenantId) {
    }
}
