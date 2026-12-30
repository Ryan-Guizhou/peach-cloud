package com.peach.captcha.constant;

/**
 * 验证码组件的固定常量。
 *
 * 这里只保存不随部署变化的量；所有可配置项统一由
 * {@link com.peach.captcha.CaptchaProperties} 承载，不再维护第二套配置键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 13:35
 */
public final class CaptchaConst {

    private CaptchaConst() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 验证码配置前缀。
     */
    public static final String CAPTCHA_PREFIX = "peach.captcha";

    /**
     * 挑战与回执的缓存有效期（秒）；挑战一次性消费，回执同样一次性消费。
     */
    public static final long CHALLENGE_TTL_SECONDS = 180L;

    /**
     * 校验失败计数的统计窗口（秒）。
     */
    public static final long FAIL_COUNTER_TTL_SECONDS = 60L;

    /**
     * 验证码图片编码格式。
     */
    public static final String IMAGE_TYPE_PNG = "png";
}
