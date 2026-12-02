package com.peach.auth.common;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证密码盐独立、真实密码验证、坏格式拒绝及历史迁移窗口。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:30
 */
class PasswordCredentialSupportTest {

    /**
     * 验证相同密码使用独立随机盐生成不同凭证。
     */
    @Test
    void shouldUseDifferentRandomSaltForIdenticalPasswords() {
        String first = PasswordCredentialSupport.encode(" 账户测试-42 ");
        String second = PasswordCredentialSupport.encode(" 账户测试-42 ");
        assertThat(first.equals(second)).isFalse();
        assertThat(PasswordCredentialSupport.matches(" 账户测试-42 ", first, false)).isTrue();
        assertThat(PasswordCredentialSupport.matches("账户测试-42", first, false)).isFalse();
    }

    /**
     * 验证畸形、未知及缺失的存储凭证均不能通过认证。
     */
    @Test
    void shouldRejectMalformedAndUnknownStoredCredentials() {
        assertThat(PasswordCredentialSupport.matches("fixture", null, false)).isFalse();
        assertThat(PasswordCredentialSupport.matches("fixture", "pbkdf2-sha256$600000$bad$bad", true)).isFalse();
        assertThat(PasswordCredentialSupport.matches("fixture", "unknown-format", true)).isFalse();
    }

    /**
     * 验证旧格式凭证仅在明确开启的迁移窗口内被接受。
     */
    @Test
    void shouldRequireAnExplicitUnexpiredLegacyWindow() {
        String old = Base64.getEncoder().encodeToString("fixture".getBytes(StandardCharsets.UTF_8));
        assertThat(PasswordCredentialSupport.matches("fixture", old, false)).isFalse();
        assertThat(PasswordCredentialSupport.matches("fixture", old, true)).isTrue();
        assertThat(PasswordCredentialSupport.matches("Fixture", old, true)).isFalse();
        Instant now = Instant.parse("2026-12-01T00:00:00Z");
        assertThat(PasswordCredentialSupport.isLegacyUpgradeAllowed(null, now)).isFalse();
        assertThat(PasswordCredentialSupport.isLegacyUpgradeAllowed(now.toString(), now)).isFalse();
        assertThat(PasswordCredentialSupport.isLegacyUpgradeAllowed(now.plusSeconds(1).toString(), now)).isTrue();
    }
}
