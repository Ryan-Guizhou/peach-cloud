package com.peach.rocket.security;

import com.peach.rocket.exception.MqException;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 使用 AES-GCM 与关联数据认证消息内容及信封元数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
public class AesGcmMqPayloadEncryptor implements MqPayloadEncryptor {

    /**
     * 消息加密初始向量长度。
     */
    private static final int IV_LENGTH = 12;

    /**
     * 消息认证标签位数。
     */
    private static final int TAG_LENGTH_BIT = 128;

    private final MqKeyProvider keyProvider;

    private final SecureRandom secureRandom = new SecureRandom();

    public AesGcmMqPayloadEncryptor(MqKeyProvider keyProvider) {
        this.keyProvider = keyProvider;
    }

    @Override
    public MqEncryptionResult encrypt(byte[] plainBytes, MqEncryptionContext context) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyProvider.getKey(context.keyId()), "AES"), new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            authenticate(cipher, context);
            byte[] encrypted = cipher.doFinal(plainBytes);
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);
            buffer.put(iv).put(encrypted);
            return new MqEncryptionResult(buffer.array(), context.algorithm(), context.keyId());
        } catch (Exception ex) {
            throw new MqException("Failed to encrypt MQ payload", ex);
        }
    }

    @Override
    public byte[] decrypt(byte[] cipherBytes, MqEncryptionContext context) {
        if (cipherBytes == null || cipherBytes.length < IV_LENGTH + TAG_LENGTH_BIT / Byte.SIZE) {
            throw new MqException("Invalid MQ encrypted payload length");
        }
        try {
            byte[] iv = Arrays.copyOfRange(cipherBytes, 0, IV_LENGTH);
            byte[] encrypted = Arrays.copyOfRange(cipherBytes, IV_LENGTH, cipherBytes.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyProvider.getKey(context.keyId()), "AES"), new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            authenticate(cipher, context);
            return cipher.doFinal(encrypted);
        } catch (Exception ex) {
            throw new MqException("Failed to decrypt MQ payload", ex);
        }
    }

    /**
     * 为消息加解密绑定认证数据。
     *
     * @param cipher 加密实例
     * @param context 调用上下文
     */
    private void authenticate(Cipher cipher, MqEncryptionContext context) {
        if (!"AES_GCM_AAD".equals(context.algorithm())) {
            throw new MqException("Unsupported MQ encryption algorithm");
        }
        byte[] aad = context.associatedData();
        if (aad == null || aad.length == 0) {
            throw new MqException("Authenticated MQ envelope requires associated data");
        }
        cipher.updateAAD(aad);
    }
}
