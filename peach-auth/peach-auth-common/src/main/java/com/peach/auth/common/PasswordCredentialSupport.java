package com.peach.auth.common;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Base64;

/**
 * 本地密码使用带随机盐的 PBKDF2-HMAC-SHA256 单向哈希。
 * 旧 Base64 仅在明确配置迁移截止时间且真实密码验证成功时兼容。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:30
 */
public final class PasswordCredentialSupport {

    /** 存储协议的算法前缀。 */
    private static final String PREFIX = "pbkdf2-sha256$600000$";

    /** 每次密码派生执行的迭代次数。 */
    private static final int ITERATIONS = 600_000;

    /** 随机盐的字节数。 */
    private static final int SALT_BYTES = 16;

    /** 哈希输出的位数。 */
    private static final int HASH_BITS = 256;

    /** 密码盐使用独立安全随机数源。 */
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 未找到账号或凭证格式非法时仍执行等量密码派生。 */
    private static final byte[] DUMMY_SALT = new byte[SALT_BYTES];

    private PasswordCredentialSupport() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 将新密码编码为随机盐的不可逆存储值；空密码或加密基础设施故障时拒绝写入。
     * @param password 用户实际密码，不做修剪
     * @return 带算法及迭代参数的哈希
     */
    public static String encode(String password) {
        if (password == null || password.isBlank() || password.length() > 1024) {
            throw new IllegalArgumentException("Invalid password");
        }

        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] digest = derive(password, salt);
        try {
            return PREFIX + Base64.getEncoder().encodeToString(salt)
                    + "$" + Base64.getEncoder().encodeToString(digest);
        } finally {
            Arrays.fill(digest, (byte) 0);
        }
    }

    /**
     * 校验当前请求密码；未知或损坏凭证明确失败，旧凭证只在受控窗口内精确匹配。
     * @param password 用户实际密码
     * @param stored 数据库保存的凭证
     * @param allowLegacy 是否允许已知 Base64 历史格式迁移
     * @return 密码真实匹配时返回 true
     */
    public static boolean matches(String password, String stored, boolean allowLegacy) {
        if (password == null || password.isBlank() || password.length() > 1024) {
            return false;
        }

        if (isHashed(stored)) {
            String[] parts = stored.substring(PREFIX.length()).split("\\$", -1);
            if (parts.length == 2) {
                try {
                    byte[] salt = Base64.getDecoder().decode(parts[0]);
                    byte[] expected = Base64.getDecoder().decode(parts[1]);
                    if (salt.length == SALT_BYTES && expected.length == HASH_BITS / Byte.SIZE) {
                        byte[] actual = derive(password, salt);
                        try {
                            return MessageDigest.isEqual(actual, expected);
                        } finally {
                            Arrays.fill(actual, (byte) 0);
                        }
                    }
                } catch (IllegalArgumentException exception) {
                    // 不接受损坏的存储格式，也不将它降级为历史密码。
                }
            }

            Arrays.fill(derive(password, DUMMY_SALT), (byte) 0);
            return false;
        }

        Arrays.fill(derive(password, DUMMY_SALT), (byte) 0);
        if (!allowLegacy || stored == null || stored.length() > 32 || stored.isEmpty()) {
            return false;
        }

        byte[] input = password.getBytes(StandardCharsets.UTF_8);
        byte[] encoded = Base64.getEncoder().encode(input);
        try {
            return MessageDigest.isEqual(encoded, stored.getBytes(StandardCharsets.UTF_8));
        } finally {
            Arrays.fill(input, (byte) 0);
            Arrays.fill(encoded, (byte) 0);
        }
    }

    /**
     * 判断存储值是否属于当前密码哈希协议；完整校验由 matches 完成。
     * @param stored 数据库凭证
     * @return 当前协议前缀匹配时返回 true
     */
    public static boolean isHashed(String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    /**
     * 解析受控迁移窗口；配置缺失、损坏或已过期均禁止历史格式。
     * @param cutoff ISO-8601 UTC 截止时间
     * @param now 当前时间
     * @return 仅配置有效且尚未截止时返回 true
     */
    public static boolean isLegacyUpgradeAllowed(String cutoff, Instant now) {
        if (cutoff == null || cutoff.isBlank() || now == null) {
            return false;
        }

        try {
            return now.isBefore(Instant.parse(cutoff));
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    /**
     * 使用 JDK 标准密码派生实现计算哈希，失败时不回退到较弱算法。
     * @param password 原始密码
     * @param salt 随机盐或用于拒绝路径的固定占位盐
     * @return 派生结果
     */
    private static byte[] derive(String password, byte[] salt) {
        char[] characters = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(characters, salt, ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Password hashing is unavailable", exception);
        } finally {
            spec.clearPassword();
            Arrays.fill(characters, '\0');
        }
    }
}
