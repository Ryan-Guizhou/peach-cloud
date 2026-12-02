package com.peach.auth.service.support;

import com.peach.common.security.VersionedSecretCipher;
import com.peach.common.util.encrypt.EncryptKeyProfile;
import com.peach.common.util.encrypt.EncryptKeyResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

/**
 * 身份服务启动时验证显式密钥，禁止使用构件内固定密钥或共用登录索引密钥。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 10:00
 */
@Component
@RequiredArgsConstructor
public class IdentityCryptographyConfiguration implements InitializingBean {

    private final Environment environment;

    @Override
    public void afterPropertiesSet() {
        VersionedSecretCipher.requireConfigured();
        byte[] encryption = EncryptKeyResolver.resolve(EncryptKeyProfile.AES);
        byte[] identity = Base64.getDecoder().decode(environment.getRequiredProperty("peach.auth.identity.hmac-key"));
        byte[] service = Base64.getDecoder().decode(environment.getRequiredProperty("peach.internal-service.signing-key"));
        try {
            if (identity.length < 32 || service.length < 32 || MessageDigest.isEqual(encryption, identity)
                    || MessageDigest.isEqual(identity, service) || MessageDigest.isEqual(encryption, service)) {
                throw new IllegalStateException("Independent encryption, identity and service signing keys are required");
            }
        } finally {
            Arrays.fill(encryption, (byte) 0);
            Arrays.fill(identity, (byte) 0);
            Arrays.fill(service, (byte) 0);
        }
    }
}
