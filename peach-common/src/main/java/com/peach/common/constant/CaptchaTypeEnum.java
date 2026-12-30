package com.peach.common.constant;

/**
 * 登录验证码类型。
 * 认证服务按数据库登录策略选择实现，平台设置按同一取值校验管理员提交；
 * 两处必须共用这份定义，避免合法取值在多个模块各自硬编码后出现分歧。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 20:35
 */
public enum CaptchaTypeEnum {

    BLOCKPUZZLE("BLOCKPUZZLE", "滑块拼图"),

    CLICKWORD("CLICKWORD", "文字点选");

    /**
     * 滑块拼图的类型编码，供需要编译期常量的校验注解引用。
     */
    public static final String BLOCKPUZZLE_CODE = "BLOCKPUZZLE";

    /**
     * 文字点选的类型编码，供需要编译期常量的校验注解引用。
     */
    public static final String CLICKWORD_CODE = "CLICKWORD";

    /**
     * 匹配全部合法类型编码的正则；新增类型时必须同步本常量，否则新类型无法通过入口校验。
     */
    public static final String PATTERN = BLOCKPUZZLE_CODE + "|" + CLICKWORD_CODE;

    private final String code;

    private final String value;

    CaptchaTypeEnum(String code, String value) {
        this.code = code;
        this.value = value;
    }

    /**
     * 返回写入数据库与配置的稳定编码。
     *
     * @return 类型编码
     */
    public String getCode() {
        return code;
    }

    /**
     * 返回类型的中文描述。
     *
     * @return 中文描述
     */
    public String getValue() {
        return value;
    }

    /**
     * 判断编码是否为可用的登录验证码类型；未知值返回 false，由调用方决定回退策略。
     *
     * @param code 待判断的编码
     * @return 属于已支持类型时返回 true
     */
    public static boolean supports(String code) {
        for (CaptchaTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
}
