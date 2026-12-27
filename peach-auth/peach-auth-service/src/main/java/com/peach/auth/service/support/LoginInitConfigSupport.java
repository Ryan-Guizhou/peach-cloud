package com.peach.auth.service.support;

import com.peach.auth.common.AuthLoginValueSetConst;
import com.peach.auth.vo.LoginInitVO;
import com.peach.captcha.constant.CaptchaEnum;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录初始化配置解析，从 setting 值集加载并合并本地默认值。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
@Slf4j
@Component
@RequiredArgsConstructor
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

    public LoginInitVO buildLoginInit(String publicKey) {
        Map<String, String> config = loadLoginConfigMap();
        LoginInitVO initVO = new LoginInitVO();
        initVO.setSystemName(config.getOrDefault(AuthLoginValueSetConst.SYSTEM_NAME, DEFAULT_SYSTEM_NAME));
        initVO.setSystemDescription(config.getOrDefault(AuthLoginValueSetConst.SYSTEM_DESCRIPTION, DEFAULT_SYSTEM_DESCRIPTION));
        initVO.setPublicKey(publicKey);
        initVO.setEncryptionAlgorithm(config.getOrDefault(AuthLoginValueSetConst.ENCRYPTION_ALGORITHM, DEFAULT_ENCRYPTION_ALGORITHM));
        initVO.setCaptchaType(config.getOrDefault(AuthLoginValueSetConst.CAPTCHA_TYPE,
                CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE.getCode()));
        initVO.setCaptchaRequired(parseBoolean(config.get(AuthLoginValueSetConst.CAPTCHA_ENABLED), true));
        initVO.setLoginConfig(config);
        return initVO;
    }

    public boolean isCaptchaRequired() {
        return parseBoolean(loadLoginConfigMap().get(AuthLoginValueSetConst.CAPTCHA_ENABLED), true);
    }

    public String resolveCaptchaType() {
        String captchaType = loadLoginConfigMap().get(AuthLoginValueSetConst.CAPTCHA_TYPE);
        if (StringUtil.isBlank(captchaType)) {
            return CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE.getCode();
        }
        return StringUtil.trim(captchaType);
    }

    private Map<String, String> loadLoginConfigMap() {
        Map<String, String> defaults = defaultConfig();
        Long version = loginInitConfigCache.currentVersion();
        Map<String, String> loaded = version == null
                ? loginInitConfigCache.loadFromSetting()
                : loginInitConfigCache.load(version);
        if (loaded == null) {
            log.warn("Failed to load login value set from setting service, using defaults");
            return defaults;
        }
        if (loaded.isEmpty()) {
            return defaults;
        }
        Map<String, String> merged = new LinkedHashMap<>(defaults);
        merged.putAll(loaded);
        return merged;
    }

    private Map<String, String> defaultConfig() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put(AuthLoginValueSetConst.SYSTEM_NAME, DEFAULT_SYSTEM_NAME);
        defaults.put(AuthLoginValueSetConst.SYSTEM_DESCRIPTION, DEFAULT_SYSTEM_DESCRIPTION);
        defaults.put(AuthLoginValueSetConst.ENCRYPTION_ALGORITHM, DEFAULT_ENCRYPTION_ALGORITHM);
        defaults.put(AuthLoginValueSetConst.CAPTCHA_ENABLED, "true");
        defaults.put(AuthLoginValueSetConst.CAPTCHA_TYPE, CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE.getCode());
        return defaults;
    }

    private static boolean parseBoolean(String value, boolean defaultValue) {
        if (StringUtil.isBlank(value)) {
            return defaultValue;
        }
        return "1".equals(value) || "true".equalsIgnoreCase(StringUtil.trim(value)) || "Y".equalsIgnoreCase(StringUtil.trim(value));
    }
}
