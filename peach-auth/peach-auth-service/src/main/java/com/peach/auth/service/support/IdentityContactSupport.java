package com.peach.auth.service.support;

import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 已验证登录标识规范化与独立HMAC索引，不复用字段加密密钥。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Indexed
@Component
@RequiredArgsConstructor
public class IdentityContactSupport {
    private final Environment environment;

    /** 规范化显式联系方式类型，拒绝掩码、存储密文和歧义标识。 */
    public String normalize(String type, String value) {
        ThrowUtil.throwIf(value == null, () -> new BusinessException("Contact is required"));
        String normalized = value.trim();
        if ("EMAIL".equals(type)) {
            normalized = normalized.toLowerCase(Locale.ROOT);
            ThrowUtil.throwIf(normalized.length() > 254 || !normalized.matches("[A-Za-z0-9.!#$%&'+/=?^_`{|}~-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"),
                    () -> new BusinessException("Invalid email address"));
        } else if ("MOBILE_PHONE".equals(type)) {
            ThrowUtil.throwIf(!normalized.matches("\\+?[1-9][0-9]{7,14}"),
                    () -> new BusinessException("Invalid mobile number"));
        } else {
            throw new BusinessException("Unsupported contact type");
        }
        return normalized;
    }

    /** 明确类型参与索引，账号与邮箱、手机号不存在隐式混查。 */
    public String loginHash(String type, String value) {
        return hmac("LOGIN:" + type + ":" + normalize(type, value));
    }

    /** 验证码使用挑战ID和用途绑定的HMAC，低熵验证码不以裸摘要存储。 */
    public String hmac(String value) {
        try {
            String configured = environment.getProperty("peach.auth.identity.hmac-key");
            ThrowUtil.throwIf(configured == null, () -> new BusinessException("Identity verification is not configured"));
            byte[] key = Base64.getDecoder().decode(configured);
            ThrowUtil.throwIf(key.length < 32, () -> new BusinessException("Identity verification key is invalid"));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new BusinessException("Identity verification is unavailable");
        }
    }
}
