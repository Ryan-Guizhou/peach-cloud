package com.peach.auth.service.support;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.factory.CaptchaServiceFactory;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaCacheService;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.constant.CaptchaTypeEnum;
import com.peach.common.response.Response;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 仅为认证服务装配可切换的验证码，类型由数据库登录策略决定。
 * 登录策略在运行期可能改变验证方式，因此这里一次性装配全部已支持的登录类型；
 * 各类型共享同一缓存 Bean，但挑战与回执的缓存键彼此独立。
 * 关闭 peach.captcha.enabled 时不装配本类，由自动配置提供的拒绝实现兜底，
 * 避免绕过开关继续签发挑战。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 17:57
 */
@Component
@ConditionalOnProperty(prefix = "peach.captcha", name = "enabled", havingValue = "true", matchIfMissing = true)
public class LoginCaptchaService implements CaptchaService {

    private final Map<String, CaptchaService> providers;

    /**
     * 按启动配置一次性装配全部已支持的登录类型，各类型共享同一缓存实现。
     *
     * @param properties 验证码配置
     * @param cache 当前上下文的缓存实现
     */
    public LoginCaptchaService(CaptchaProperties properties, CaptchaCacheService cache) {
        Map<String, CaptchaService> registered = new LinkedHashMap<>();
        for (CaptchaTypeEnum type : CaptchaTypeEnum.values()) {
            registered.put(type.getCode(), CaptchaServiceFactory.createService(properties, cache, type.getCode()));
        }
        this.providers = Map.copyOf(registered);
    }

    @Override
    public void init(CaptchaProperties config) {
        // 各类型已在构造时按启动配置完成初始化，运行期不再重新装载。
    }

    @Override
    public Response get(CaptchaVO request) {
        return resolve(request).get(request);
    }

    @Override
    public Response check(CaptchaVO request) {
        return resolve(request).check(request);
    }

    @Override
    public Response verification(CaptchaVO request) {
        return resolve(request).verification(request);
    }

    /**
     * 按请求类型选择已装配的验证码实现；类型缺失或未装配时直接失败，不回退到其他类型。
     *
     * @param request 验证码请求
     * @return 对应类型的验证码服务
     * @throws IllegalArgumentException 请求类型为空或未装配
     */
    private CaptchaService resolve(CaptchaVO request) {
        String type = request == null ? null : request.getCaptchaType();
        CaptchaService service = type == null ? null : providers.get(type);
        if (service == null) {
            throw new IllegalArgumentException("Unsupported login captcha type: " + type);
        }
        return service;
    }
}
