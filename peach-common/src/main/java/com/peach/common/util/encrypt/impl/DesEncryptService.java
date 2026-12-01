package com.peach.common.util.encrypt.impl;

import com.peach.common.util.encrypt.AbstractCbcEncrypt;
import com.peach.common.util.encrypt.EncryptConst;
import com.peach.common.util.encrypt.EncryptKeyProfile;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESKeySpec;
import javax.crypto.spec.IvParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/**
 * DES/CBC/PKCS5Padding 实现。密钥加载顺序见
 * com.peach.common.util.encrypt.EncryptKeyResolver，对应配置项为
 * EncryptConst#DES_KEY_PROPERTY、EncryptConst#DES_KEY_ENV 与
 * EncryptConst#DES_DEFAULT_KEY_FILE。DESKeySpec 仅使用前 8 字节。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 16:13
 */
public class DesEncryptService extends AbstractCbcEncrypt {

    /**
     * DES 版本化密文里的算法名。
     */
    private static final String PAYLOAD_ALGORITHM = "DES-CBC";

    /**
     * DES-CBC 的密码变换名。
     */
    private static final String CIPHER_TRANSFORMATION = "DES/CBC/PKCS5Padding";

    /**
     * DES 初始向量长度，单位字节。
     */
    private static final int IV_LENGTH_BYTES = 8;

    /**
     * 旧版 DES-CBC 使用的固定初始向量。
     */
    private static final byte[] LEGACY_IV = "SHA1PRNG".getBytes(StandardCharsets.UTF_8);

    public DesEncryptService(String algorithm) {
        super(EncryptKeyProfile.DES, algorithm);
    }

    @Override
    protected String payloadAlgorithm() {
        return PAYLOAD_ALGORITHM;
    }

    @Override
    protected int ivLengthBytes() {
        return IV_LENGTH_BYTES;
    }

    @Override
    protected Cipher createCipher(int mode, byte[] iv) throws GeneralSecurityException {
        return createCbcCipher(mode, iv);
    }

    @Override
    protected Cipher createLegacyCipher(int mode) throws GeneralSecurityException {
        return createCbcCipher(mode, LEGACY_IV);
    }

    /**
     * 按模式和初始向量创建 DES CBC 密码器。
     *
     * @param mode 密码模式
     * @param iv 初始向量
     * @return 处理结果
     */
    private Cipher createCbcCipher(int mode, byte[] iv) throws GeneralSecurityException {
        DESKeySpec desKeySpec = new DESKeySpec(resolveKeyBytes());
        SecretKeyFactory keyFactory = SecretKeyFactory.getInstance(keyAlgorithm());
        SecretKey secretKey = keyFactory.generateSecret(desKeySpec);
        Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
        cipher.init(mode, secretKey, new IvParameterSpec(iv));
        return cipher;
    }
}
