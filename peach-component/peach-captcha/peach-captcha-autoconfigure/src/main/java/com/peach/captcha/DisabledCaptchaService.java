package com.peach.captcha;

import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.response.Response;
import com.peach.common.response.StatusEnum;

/**
 * 关闭验证码能力时装配的实现。
 * 不生成挑战、不签发回执，所有请求都返回验证码失效，
 * 使登录链路可以在没有验证码的情况下正常启动，而不会静默放行未校验的请求。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 20:40
 */
public class DisabledCaptchaService implements CaptchaService {

    @Override
    public void init(CaptchaProperties properties) {
        // 该实现不持有配置与缓存，初始化时无需任何动作。
    }

    @Override
    public Response get(CaptchaVO captchaVO) {
        return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
    }

    @Override
    public Response check(CaptchaVO captchaVO) {
        return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
    }

    @Override
    public Response verification(CaptchaVO captchaVO) {
        return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
    }
}
