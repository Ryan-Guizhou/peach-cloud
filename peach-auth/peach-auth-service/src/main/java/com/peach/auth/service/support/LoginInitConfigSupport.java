package com.peach.auth.service.support;

import com.peach.auth.common.AuthLoginValueSetConst;
import com.peach.auth.vo.LoginInitVO;
import com.peach.common.constant.CaptchaTypeEnum;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.util.StringUtil;
import io.micrometer.core.instrument.Metrics;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录初始化配置解析，从 setting 值集加载并合并本地默认值。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
@Component
@RequiredArgsConstructor
@Validated
public class LoginInitConfigSupport {

    /**
     * 值集没有系统名称时使用的默认名称。
     */
    private static final String DEFAULT_SYSTEM_NAME = "Peach Cloud DataOS";

    /**
     * 值集没有系统描述时使用的默认描述。
     */
    private static final String DEFAULT_SYSTEM_DESCRIPTION = "面向机构的数据治理、权限和业务协同平台";

    /**
     * 值集没有加密算法时使用的默认算法。
     */
    private static final String DEFAULT_ENCRYPTION_ALGORITHM = "RSA-OAEP";

    private final LoginInitConfigCache loginInitConfigCache;

    /**
     * 构建公开的登录初始化参数。
     *
     * @param publicKey 配置公钥
     * @return 登录初始化信息
     */
    public LoginInitVO buildLoginInit(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String publicKey) {
        Map<String, String> config = loadLoginConfigMap();
        LoginInitVO initVO = new LoginInitVO();
        initVO.setSystemName(config.getOrDefault(AuthLoginValueSetConst.SYSTEM_NAME, DEFAULT_SYSTEM_NAME));
        initVO.setSystemDescription(config.getOrDefault(AuthLoginValueSetConst.SYSTEM_DESCRIPTION, DEFAULT_SYSTEM_DESCRIPTION));
        initVO.setPublicKey(publicKey);
        initVO.setEncryptionAlgorithm(config.getOrDefault(AuthLoginValueSetConst.ENCRYPTION_ALGORITHM, DEFAULT_ENCRYPTION_ALGORITHM));
        initVO.setCaptchaType(captchaType(config));
        initVO.setCaptchaRequired(parseBoolean(config.get(AuthLoginValueSetConst.CAPTCHA_ENABLED), true));
        initVO.setLoginConfig(config);
        return initVO;
    }

    /**
     * 从同一次配置读取中确定登录挑战。
     *
     * @return 验证码类型，关闭时返回空值
     */
    public String requiredCaptchaType() {
        Map<String, String> config = loadLoginConfigMap();
        if (!parseBoolean(config.get(AuthLoginValueSetConst.CAPTCHA_ENABLED), true)) {
            return null;
        }
        return captchaType(config);
    }

    /**
     * 限制登录端只选择已装配的验证码类型，未知值回退到滑块。
     *
     * @param config 登录配置
     * @return 数据库中选择且受支持的类型编码
     */
    private String captchaType(Map<String, String> config) {
        String configured = config.get(AuthLoginValueSetConst.CAPTCHA_TYPE);
        return CaptchaTypeEnum.supports(configured)
                ? configured : CaptchaTypeEnum.BLOCKPUZZLE.getCode();
    }

    /**
     * 读取登录相关配置并按键组织。
     *
     * @return 配置键值映射
     */
    private Map<String, String> loadLoginConfigMap() {
        Map<String, String> defaults = defaultConfig();
        Long version = loginInitConfigCache.currentVersion();
        Map<String, String> loaded = version == null
                ? loginInitConfigCache.loadFromSetting()
                : loginInitConfigCache.load(version);
        if (loaded == null) {
            Metrics.counter("peach.login.policy.fallback").increment();
            return defaults;
        }
        if (loaded.isEmpty()) {
            return defaults;
        }
        Map<String, String> merged = new LinkedHashMap<>(defaults);
        merged.putAll(loaded);
        return merged;
    }

    /**
     * 构造缺少配置时的登录默认值。
     *
     * @return 默认配置映射
     */
    private Map<String, String> defaultConfig() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put(AuthLoginValueSetConst.SYSTEM_NAME, DEFAULT_SYSTEM_NAME);
        defaults.put(AuthLoginValueSetConst.SYSTEM_DESCRIPTION, DEFAULT_SYSTEM_DESCRIPTION);
        defaults.put(AuthLoginValueSetConst.ENCRYPTION_ALGORITHM, DEFAULT_ENCRYPTION_ALGORITHM);
        defaults.put(AuthLoginValueSetConst.CAPTCHA_ENABLED, "true");
        defaults.put(AuthLoginValueSetConst.CAPTCHA_TYPE, CaptchaTypeEnum.BLOCKPUZZLE.getCode());
        return defaults;
    }

    /**
     * 解析开关值并处理未配置的情况。
     *
     * @param value 待处理的值
     * @param defaultValue 默认值
     * @return 开关的有效值
     */
    private static boolean parseBoolean(String value, boolean defaultValue) {
        if (StringUtil.isBlank(value)) {
            return defaultValue;
        }
        String flag = StringUtil.trim(value);
        return !("0".equals(flag) || "false".equalsIgnoreCase(flag) || "N".equalsIgnoreCase(flag));
    }
}
