package com.peach.captcha.factory;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.constant.CaptchaEnum;
import com.peach.captcha.provider.CaptchaServiceProvider;
import com.peach.captcha.service.CaptchaCacheService;
import com.peach.captcha.service.CaptchaService;
import com.peach.captcha.service.impl.AbstractCacheService;
import com.peach.common.loader.CustomServiceLoader;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码服务工厂。
 * 按验证方式索引 SPI 提供者，并绑定当前上下文的缓存后完成初始化。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Slf4j
public final class CaptchaServiceFactory {

    /**
     * 按验证方式索引的服务提供者。
     */
    private static final Map<String, CaptchaServiceProvider> SERVICE_PROVIDERS = new ConcurrentHashMap<>();

    static {
        List<CaptchaServiceProvider> providers = CustomServiceLoader.load(CaptchaServiceProvider.class);
        for (CaptchaServiceProvider provider : providers) {
            SERVICE_PROVIDERS.put(provider.type(), provider);
            log.info("Captcha provider registered, type={}", provider.type());
        }
    }

    private CaptchaServiceFactory() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 按配置中的验证方式创建服务，并绑定同一上下文的缓存 Bean。
     *
     * @param config 验证码配置
     * @param cacheService 当前上下文的缓存实现
     * @return 初始化完成的验证码服务
     */
    public static CaptchaService getCaptchaService(CaptchaProperties config, CaptchaCacheService cacheService) {
        Objects.requireNonNull(config, "config");
        CaptchaEnum.CaptchaServiceType type = config.getServiceType();
        return createService(config, cacheService, type == null
                ? CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE.getCode()
                : type.getCode());
    }

    /**
     * 按指定类型创建服务，供同一应用装配多种验证方式时使用。
     * 每个 Spring 应用上下文都会得到新实例，配置与图片资源不跨上下文共享。
     *
     * @param config 验证码配置
     * @param cacheService 当前上下文的缓存实现
     * @param type 已注册的验证方式编码
     * @return 初始化完成的验证码服务
     * @throws IllegalArgumentException 类型未注册
     */
    public static CaptchaService createService(CaptchaProperties config, CaptchaCacheService cacheService, String type) {
        Objects.requireNonNull(config, "config");
        CaptchaServiceProvider provider = SERVICE_PROVIDERS.get(type);
        if (provider == null) {
            throw new IllegalArgumentException("Unsupported captcha type: " + type);
        }
        CaptchaService captchaService = Objects.requireNonNull(provider.createCaptchaService(),
                "Captcha service provider returned null");
        if (captchaService instanceof AbstractCacheService cacheAware) {
            cacheAware.bindCacheService(Objects.requireNonNull(cacheService, "cacheService"));
        }
        captchaService.init(config);
        return captchaService;
    }
}
