package com.peach.auth.common;

/**
 * 登录权限的资源类型与用户、机构启用状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29
 */
public final class AuthPermissionConst {

    private AuthPermissionConst() {
    }

    public static final String API = "API";
    public static final String BUTTON = "BUTTON";
    public static final String ENABLED = "ENABLE";
    public static final String LEGACY_ENABLED = "1";

    /** 兼容历史数字状态码。 */
    public static boolean isEnabled(String status) {
        return ENABLED.equals(status) || LEGACY_ENABLED.equals(status);
    }
}
