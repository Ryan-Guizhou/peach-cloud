package com.peach.auth.service.support;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.CaptchaServiceAutoconfigure;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaCacheService;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.response.Response;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Properties;

/**
 * 仅为认证服务装配可切换的验证码，类型由登录策略决定。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 17:57
 */
@Component
public class LoginCaptchaService implements CaptchaService {

    private final Map<String, CaptchaService> providers;

    /**
     * 按应用级配置创建两个实例，共用同一凭证缓存。
     */
    public LoginCaptchaService(CaptchaProperties properties, CaptchaCacheService cache) {
        providers = Map.of(
                "BLOCKPUZZLE", CaptchaServiceAutoconfigure.createService(properties, cache, "BLOCKPUZZLE"),
                "CLICKWORD", CaptchaServiceAutoconfigure.createService(properties, cache, "CLICKWORD"));
    }

    @Override
    public void init(Properties config) {
        throw new IllegalStateException("Login captcha providers are initialized at startup");
    }

    @Override
    public Response get(CaptchaVO request) {
        return providers.get(request.getCaptchaType()).get(request);
    }

    @Override
    public Response check(CaptchaVO request) {
        return providers.get(request.getCaptchaType()).check(request);
    }

    @Override
    public Response verification(CaptchaVO request) {
        return providers.get(request.getCaptchaType()).verification(request);
    }
}
