package com.peach.captcha.util;

import com.peach.common.util.PeachSecureRandom;
import com.peach.common.util.StringUtil;
import org.apache.commons.lang3.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;

/**
 * 验证码答案与坐标的 AES-GCM 加解密。
 * 密文格式为 IV 后接密文，GCM 认证标签保证篡改后解密失败，而不是返回脏数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/21 18:06
 */
public final class AesUtil {

    /**
     * 加解密算法，GCM 自带完整性校验。
     */
    private static final String ALGORITHM = "AES/GCM/NoPadding";

    /**
     * GCM 初始化向量字节数。
     */
    private static final int GCM_IV_LENGTH = 12;

    /**
     * GCM 认证标签长度（位）。
     */
    private static final int GCM_TAG_LENGTH = 128;

    /**
     * 每次挑战使用的密钥长度，AES-128 要求 16 字节。
     */
    private static final int KEY_LENGTH = 16;

    private AesUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 生成一次性挑战密钥；同一挑战的加密与解密必须使用同一把密钥。
     *
     * @return 16 位字母数字密钥
     */
    public static String getKey() {
        return RandomUtils.getRandomString(KEY_LENGTH);
    }

    /**
     * 加密内容，返回 IV 与密文拼接后的 base64 文本。
     *
     * @param content 待加密内容
     * @param encryptKey 加密密钥，为空时原样返回内容
     * @return base64 编码的密文
     * @throws GeneralSecurityException 加密失败
     */
    public static String aesEncrypt(String content, String encryptKey) throws GeneralSecurityException {
        if (StringUtils.isBlank(encryptKey)) {
            return content;
        }
        byte[] iv = new byte[GCM_IV_LENGTH];
        PeachSecureRandom.get().nextBytes(iv);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE,
                new SecretKeySpec(encryptKey.getBytes(StandardCharsets.UTF_8), "AES"),
                new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        byte[] encrypted = cipher.doFinal(content.getBytes(StandardCharsets.UTF_8));
        byte[] result = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);
        return Base64.getEncoder().encodeToString(result);
    }

    /**
     * 解密 base64 密文。
     *
     * @param encryptStr base64 编码的密文
     * @param decryptKey 解密密钥，为空时原样返回内容
     * @return 解密后的明文，密文为空时返回 null
     * @throws GeneralSecurityException 密钥错误或密文被篡改
     */
    public static String aesDecrypt(String encryptStr, String decryptKey) throws GeneralSecurityException {
        if (StringUtils.isBlank(decryptKey)) {
            return encryptStr;
        }
        if (StringUtil.isEmpty(encryptStr)) {
            return null;
        }
        byte[] encryptBytes = Base64.getDecoder().decode(encryptStr);
        if (encryptBytes.length <= GCM_IV_LENGTH) {
            throw new GeneralSecurityException("Captcha cipher text is too short to contain an IV");
        }
        byte[] iv = Arrays.copyOfRange(encryptBytes, 0, GCM_IV_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(encryptBytes, GCM_IV_LENGTH, encryptBytes.length);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(decryptKey.getBytes(StandardCharsets.UTF_8), "AES"),
                new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }
}
