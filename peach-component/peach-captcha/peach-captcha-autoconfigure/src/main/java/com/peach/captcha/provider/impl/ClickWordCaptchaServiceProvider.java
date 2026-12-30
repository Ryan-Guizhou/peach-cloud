package com.peach.captcha.provider.impl;

import com.peach.captcha.constant.CaptchaEnum;
import com.peach.captcha.provider.CaptchaServiceProvider;
import com.peach.captcha.service.CaptchaService;
import com.peach.captcha.service.impl.ClickWordCaptchaServiceImpl;

/**
 * 文字点选验证的服务提供者。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/22 11:36
 */
public class ClickWordCaptchaServiceProvider implements CaptchaServiceProvider {

    @Override
    public String type() {
        return CaptchaEnum.CaptchaServiceType.CLICKWORD.getCode();
    }

    @Override
    public CaptchaService createCaptchaService() {
        return new ClickWordCaptchaServiceImpl();
    }
}
