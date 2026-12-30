package com.peach.setting.common.constant;

import java.util.List;

/**
 * 登录页公开参数编码。
 * 这份清单是登录值集、公开读取 SQL 与管理端校验的唯一事实源；
 * 新增登录参数只改这里与对应迁移，不再在多个类里各抄一遍数量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 21:00
 */
public final class LoginOptionCodes {

    /**
     * 登录页系统名称。
     */
    public static final String SYSTEM_NAME = "AUTH_LOGIN.SYSTEM_NAME";

    /**
     * 登录页系统描述。
     */
    public static final String SYSTEM_DESCRIPTION = "AUTH_LOGIN.SYSTEM_DESCRIPTION";

    /**
     * 登录密码加密算法。
     */
    public static final String ENCRYPTION_ALGORITHM = "AUTH_LOGIN.ENCRYPTION_ALGORITHM";

    /**
     * 是否启用登录验证码。
     */
    public static final String CAPTCHA_ENABLED = "AUTH_LOGIN.CAPTCHA_ENABLED";

    /**
     * 登录验证码类型。
     */
    public static final String CAPTCHA_TYPE = "AUTH_LOGIN.CAPTCHA_TYPE";

    /**
     * 全部登录页公开参数，顺序即前端展示顺序。
     */
    public static final List<String> ALL = List.of(
            SYSTEM_NAME, SYSTEM_DESCRIPTION, ENCRYPTION_ALGORITHM, CAPTCHA_ENABLED, CAPTCHA_TYPE);

    /**
     * 必须由登录策略专用入口维护的参数，通用快码入口不得修改。
     */
    public static final List<String> POLICY_MANAGED = List.of(CAPTCHA_ENABLED, CAPTCHA_TYPE);

    private LoginOptionCodes() {
        throw new IllegalStateException("Utility class");
    }
}
