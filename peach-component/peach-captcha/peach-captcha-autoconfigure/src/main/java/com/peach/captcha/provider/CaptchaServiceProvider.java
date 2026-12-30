package com.peach.captcha.provider;

import com.peach.captcha.service.CaptchaService;

/**
 * 验证码服务提供者。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 14:56
 */
public interface CaptchaServiceProvider {

    /**
     * 返回本提供者注册的验证方式编码。
     *
     * @return 验证方式编码，需与 peach.captcha.service-type 的取值一致
     */
    String type();

    /**
     * 创建未初始化的验证码服务。
     *
     * @return 验证码服务实例，初始化由工厂在绑定缓存后统一执行
     */
    CaptchaService createCaptchaService();
}
