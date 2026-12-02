package com.peach.common.security;

import com.peach.common.util.encrypt.EncryptConst;
import com.peach.common.util.encrypt.EncryptFactory;
import com.peach.common.util.encrypt.EncryptKeyProfile;
import com.peach.common.util.encrypt.EncryptKeyResolver;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;

/**
 * 携带密钥版本的随机 AES-GCM 密文；旧格式仅在显式限时维护窗口读取。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 10:00
 */
public final class VersionedSecretCipher {

    /** 每次加密生成独立随机 nonce 的随机源。 */
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 旧密文维护窗口的截止时间格式。 */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private VersionedSecretCipher() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 使用当前密钥版本及独立随机 nonce 加密明文，不接受已有密文作为输入。
     * @param plain 待加密明文
     * @return 带版本标识的密文，空白值原样返回
     * @throws IllegalArgumentException 输入已带有密文版本前缀
     * @throws IllegalStateException 密钥不可用或加密失败
     */
    public static String encrypt(String plain) {
        if (plain == null || plain.isBlank()) {
            return plain;
        }
        if (plain.startsWith("v1:") || plain.startsWith("v2:")) {
            throw new IllegalArgumentException("Stored ciphertext is not accepted as input");
        }
        String keyId = activeId();
        byte[] key = key(keyId);
        byte[] nonce = new byte[12];
        RANDOM.nextBytes(nonce);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(aad(keyId));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] payload = Arrays.copyOf(nonce, nonce.length + encrypted.length);
            System.arraycopy(encrypted, 0, payload, nonce.length, encrypted.length);
            return "v2:" + keyId + ":AES-GCM:" + Base64.getUrlEncoder().withoutPadding().encodeToString(payload);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Secret encryption is unavailable", exception);
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    /**
     * 验证并解密带版本密文，仅在显式维护窗口内接受可识别的旧密文。
     * @param stored 存储的密文
     * @return 解密后的明文，空白值返回 null
     * @throws IllegalStateException 密钥不可用、密文认证失败或旧格式未获准读取
     */
    public static String decrypt(String stored) {
        if (stored == null || stored.isBlank()) {
            return null;
        }
        if (!stored.startsWith("v2:")) {
            String until = configured("peach.common.encrypt.legacy-read-until", "PEACH_COMMON_ENCRYPT_LEGACY_READ_UNTIL");
            if (until == null || !LocalDateTime.now().isBefore(LocalDateTime.parse(until, TIME))) {
                throw new IllegalStateException("Legacy secret migration is not enabled");
            }
            try {
                // 只将已识别旧密文交给原算法，绝不将历史明文当作迁移成功。
                if (!stored.startsWith("v1:AES-GCM:") && !stored.matches("[a-fA-F0-9]{32,}")) {
                    throw new IllegalStateException("Unknown secret format");
                }
                return EncryptFactory.getEncrypt(EncryptConst.AES).decrypt(stored);
            } catch (GeneralSecurityException exception) {
                throw new IllegalStateException("Legacy secret decryption failed", exception);
            }
        }
        String[] parts = stored.split(":", 4);
        if (parts.length != 4 || !"AES-GCM".equals(parts[2]) || !parts[1].matches("[A-Za-z0-9_-]{1,32}")) {
            throw new IllegalStateException("Invalid versioned secret format");
        }
        byte[] key = key(parts[1]);
        try {
            byte[] payload = Base64.getUrlDecoder().decode(parts[3]);
            if (payload.length < 28 || payload.length > 1048576) {
                throw new IllegalStateException("Invalid versioned secret length");
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, payload, 0, 12));
            cipher.updateAAD(aad(parts[1]));
            return new String(cipher.doFinal(payload, 12, payload.length - 12), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException("Versioned secret authentication failed", exception);
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    /**
     * 校验当前密钥可用，并清理本次读取的密钥字节。
     * @throws IllegalStateException 密钥未配置或格式无效
     */
    public static void requireConfigured() {
        byte[] key = key(activeId());
        Arrays.fill(key, (byte) 0);
    }

    private static byte[] aad(String keyId) {
        return ("PeachCloud:secret:v2:" + keyId).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 读取当前加密密钥版本，校验标识仅包含允许的字符。
     * @return 当前密钥版本标识
     * @throws IllegalStateException 密钥版本标识无效
     */
    private static String activeId() {
        String value = configured("peach.common.encrypt.aes.key-id", "PEACH_COMMON_ENCRYPT_AES_KEY_ID");
        String result = value == null ? "primary" : value;
        if (!result.matches("[A-Za-z0-9_-]{1,32}")) {
            throw new IllegalStateException("Encryption key identifier is invalid");
        }
        return result;
    }

    /**
     * 按密文中的版本读取并校验对应 AES 密钥，不回退到其他版本。
     * @param keyId 密钥版本标识
     * @return 由调用方负责清理的密钥字节
     * @throws IllegalStateException 引用的密钥不可用或长度无效
     */
    private static byte[] key(String keyId) {
        if (keyId.equals(activeId())) {
            return EncryptKeyResolver.resolve(EncryptKeyProfile.AES);
        }
        String value = configured("peach.common.encrypt.aes.keys." + keyId,
                "PEACH_COMMON_ENCRYPT_AES_KEY_" + keyId.toUpperCase(Locale.ROOT).replace('-', '_'));
        if (value == null) {
            throw new IllegalStateException("Referenced encryption key is unavailable");
        }
        byte[] key = value.startsWith(EncryptConst.BASE64_KEY_PREFIX)
                ? Base64.getDecoder().decode(value.substring(EncryptConst.BASE64_KEY_PREFIX.length()))
                : value.getBytes(StandardCharsets.UTF_8);
        if (key.length != 16 && key.length != 24 && key.length != 32) {
            throw new IllegalStateException("Referenced encryption key length is invalid");
        }
        return key;
    }

    /**
     * 优先读取显式系统属性，再读取环境变量，忽略空白配置。
     * @param property 系统属性名
     * @param variable 环境变量名
     * @return 配置值，未设置时返回 null
     */
    private static String configured(String property, String variable) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(variable);
        }
        return value == null || value.isBlank() ? null : value.trim();
    }
}
