package com.peach.common.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 内部请求的主体、受众、用途、目标、时间、随机数和正文绑定签名。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public final class ServiceRequestSignature {

    private ServiceRequestSignature() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 生成固定字段顺序的 HMAC-SHA256 签名，不接受换行分隔符注入。
     * @param key Base64 编码的服务签名密钥
     * @param caller 调用服务
     * @param audience 目标服务
     * @param action 调用用途
     * @param tenantId 目标租户
     * @param method 请求方法
     * @param path 请求路径
     * @param timestamp 请求时间
     * @param nonce 请求随机数
     * @param body 请求正文
     * @return URL 安全 Base64 签名
     * @throws IllegalArgumentException 签名输入或密钥无效
     * @throws IllegalStateException 签名算法不可用
     */
    public static String sign(String key, String caller, String audience, String action, String tenantId,
                              String method, String path, String timestamp, String nonce, byte[] body) {
        try {
            String[] fields = {caller, audience, action, tenantId, method, path, timestamp, nonce};
            for (String field : fields) {
                if (field == null || field.contains("\n") || field.contains("\r") || field.length() > 2048) {
                    throw new IllegalArgumentException("Invalid service signature input");
                }
            }
            byte[] secret = Base64.getDecoder().decode(key);
            if (secret.length < 32) {
                throw new IllegalArgumentException("Service signing key must contain at least 256 bits");
            }
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(body == null ? new byte[0] : body);
            String canonical = String.join("\n", fields) + "\n" + HexFormat.of().formatHex(digest);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Service signature unavailable", exception);
        }
    }

    /**
     * 常量时间核对签名，不输出实际签名。
     * @param expected 预期签名
     * @param actual 请求携带的签名
     * @return 是否匹配
     */
    public static boolean matches(String expected, String actual) {
        return actual != null && actual.length() == expected.length()
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), actual.getBytes(StandardCharsets.US_ASCII));
    }
}
