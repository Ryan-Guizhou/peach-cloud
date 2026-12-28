package com.peach.email.quickstart;

import com.peach.email.quickstart.retry.FixedDelayRetryPolicy;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * 守住固定退避扩展与当前发送服务合成异常输入的兼容性，不执行真实重试等待。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
class FixedDelayRetryPolicyTest {

    /**
     * 验证重试策略识别投递前的可重试失败。
     */
    @Test
    void shouldAcceptTheServicesClassifiedBeforeSendFailure() {
        FixedDelayRetryPolicy policy = new FixedDelayRetryPolicy(3, 200L);

        assertThat(policy.isRetryable(new MessagingException("SMTP connection failed before send"))).isTrue();
        assertThat(policy.computeDelayMillis(1)).isEqualTo(200L);
        assertThat(policy.computeDelayMillis(3)).isEqualTo(200L);
    }

    /**
     * 验证认证、地址和未分类异常不重试。
     */
    @Test
    void shouldRejectAuthenticationAddressAndUnclassifiedFailures() {
        FixedDelayRetryPolicy policy = new FixedDelayRetryPolicy(3, 0L);

        assertThat(policy.isRetryable(new AuthenticationFailedException())).isFalse();
        assertThat(policy.isRetryable(new SendFailedException())).isFalse();
        assertThat(policy.isRetryable(new IllegalStateException())).isFalse();
    }

    @Test
    void shouldRejectInvalidRetryBudget() {
        assertThatIllegalArgumentException().isThrownBy(() -> new FixedDelayRetryPolicy(0, 0L));
    }
}
