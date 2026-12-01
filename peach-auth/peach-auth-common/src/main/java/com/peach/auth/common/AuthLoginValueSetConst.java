package com.peach.auth.common;

/**
 * 登录初始化相关值集编码与项编码。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
public final class AuthLoginValueSetConst {

    /**
     * 登录初始化配置使用的值集编码。
     */
    public static final String VALUE_SET_CODE = "AUTH_LOGIN_CONFIG";

    /**
     * 登录页系统名称的值集项编码。
     */
    public static final String SYSTEM_NAME = "SYSTEM_NAME";

    /**
     * 登录页系统描述的值集项编码。
     */
    public static final String SYSTEM_DESCRIPTION = "SYSTEM_DESCRIPTION";

    /**
     * 登录加密算法的值集项编码。
     */
    public static final String ENCRYPTION_ALGORITHM = "ENCRYPTION_ALGORITHM";

    /**
     * 是否启用验证码的值集项编码。
     */
    public static final String CAPTCHA_ENABLED = "CAPTCHA_ENABLED";

    /**
     * 验证码类型的值集项编码。
     */
    public static final String CAPTCHA_TYPE = "CAPTCHA_TYPE";

    private AuthLoginValueSetConst() {
        throw new IllegalStateException("Utility class");
    }
}
