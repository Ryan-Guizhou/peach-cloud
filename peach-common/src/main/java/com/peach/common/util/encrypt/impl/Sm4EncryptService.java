package com.peach.common.util.encrypt.impl;

import com.peach.common.util.encrypt.AbstractCbcEncrypt;
import com.peach.common.util.encrypt.EncryptConst;
import com.peach.common.util.encrypt.EncryptKeyProfile;
import com.peach.common.util.encrypt.support.BouncyCastleProviderSupport;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/**
 * SM4/CBC/PKCS5Padding 实现。依赖 BouncyCastle Provider 提供 SM4 算法支持。密钥加载顺序见
 * com.peach.common.util.encrypt.EncryptKeyResolver，对应配置项为
 * EncryptConst#SM4_KEY_PROPERTY、EncryptConst#SM4_KEY_ENV 与
 * EncryptConst#SM4_DEFAULT_KEY_FILE。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 16:13
 */
public class Sm4EncryptService extends AbstractCbcEncrypt {

    /**
     * SM4 版本化密文里的算法名。
     */
    private static final String PAYLOAD_ALGORITHM = "SM4-GCM";

    /**
     * SM4-GCM 的密码变换名。
     */
    private static final String GCM_TRANSFORMATION = "SM4/GCM/NoPadding";

    /**
     * SM4-CBC 的密码变换名。
     */
    private static final String CIPHER_TRANSFORMATION = "SM4/CBC/PKCS5Padding";

    /**
     * SM4-GCM 初始向量长度，单位字节。
     */
    private static final int GCM_IV_LENGTH_BYTES = 12;

    /**
     * SM4-GCM 认证标签长度，单位比特。
     */
    private static final int GCM_TAG_LENGTH_BITS = 128;

    /**
     * 旧版 SM4-CBC 使用的固定初始向量。
     */
    private static final byte[] LEGACY_IV = "PEACHSM4IV202503".getBytes(StandardCharsets.UTF_8);

    static {
        BouncyCastleProviderSupport.providerName();
    }

    public Sm4EncryptService(String algorithm) {
        super(EncryptKeyProfile.SM4, algorithm);
    }

    @Override
    protected String payloadAlgorithm() {
        return PAYLOAD_ALGORITHM;
    }

    @Override
    protected int ivLengthBytes() {
        return GCM_IV_LENGTH_BYTES;
    }

    @Override
    protected Cipher createCipher(int mode, byte[] iv) throws GeneralSecurityException {
        SecretKeySpec secretKey = new SecretKeySpec(resolveKeyBytes(), keyAlgorithm());
        Cipher cipher = Cipher.getInstance(GCM_TRANSFORMATION, BouncyCastleProviderSupport.providerName());
        cipher.init(mode, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        return cipher;
    }

    @Override
    protected Cipher createLegacyCipher(int mode) throws GeneralSecurityException {
        SecretKeySpec secretKey = new SecretKeySpec(resolveKeyBytes(), keyAlgorithm());
        Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION, BouncyCastleProviderSupport.providerName());
        cipher.init(mode, secretKey, new IvParameterSpec(LEGACY_IV));
        return cipher;
    }
}
