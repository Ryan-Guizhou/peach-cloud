package com.peach.captcha.quickstart;

import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.response.StatusEnum;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 关闭验证码能力后，登录链路仍可启动，且不会静默放行未校验的请求。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 20:50
 */
@SpringBootTest(properties = {"peach.captcha.enabled=false", "quickstart.captcha.demo.enabled=false"})
class CaptchaDisabledTest {

    private final CaptchaService captchaService;

    @Autowired
    CaptchaDisabledTest(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    /**
     * 关闭后仍装配 CaptchaService 与缓存，三个动作都返回验证码失效而不是放行。
     */
    @Test
    void disabledCapabilityStillStartsAndRejectsEveryRequest() {
        assertThat(captchaService.get(new CaptchaVO()).getCode())
                .isEqualTo(StatusEnum.API_CAPTCHA_INVALID.getCode());
        assertThat(captchaService.check(new CaptchaVO()).getCode())
                .isEqualTo(StatusEnum.API_CAPTCHA_INVALID.getCode());
        assertThat(captchaService.verification(new CaptchaVO()).getCode())
                .isEqualTo(StatusEnum.API_CAPTCHA_INVALID.getCode());
    }
}
