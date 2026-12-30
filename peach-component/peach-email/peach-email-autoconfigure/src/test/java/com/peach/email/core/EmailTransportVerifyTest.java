package com.peach.email.core;

import com.peach.email.enums.MailFailureKind;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证传输校验契约：默认实现保持向后兼容，失败结果必须携带阶段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:10
 */
class EmailTransportVerifyTest {

    /**
     * 未覆盖 verify 的第三方传输应保持可用，保证接口新增方法向后兼容。
     */
    @Test
    void defaultVerifyShouldKeepThirdPartyTransportCompatible() {
        EmailTransport transport = new EmailTransport() {
            @Override
            public String getName() {
                return "legacy";
            }

            @Override
            public SendResult send(EmailMessage message, EmailContext context) {
                return SendResult.success("legacy", "m", 1L);
            }
        };

        TransportStatus status = transport.verify(new EmailContext("localhost", 25, false,
                "u", "p", new Properties()));

        assertThat(status.available()).isTrue();
        assertThat(status.failureKind()).isNull();
    }

    /**
     * 失败结果必须携带失败阶段，未指定时按永久失败处理。
     */
    @Test
    void unavailableShouldCarryFailureKind() {
        TransportStatus status = TransportStatus.unavailable(null, "boom", 5L);

        assertThat(status.available()).isFalse();
        assertThat(status.failureKind()).isEqualTo(MailFailureKind.PERMANENT_BEFORE_SEND);
        assertThat(status.detail()).isEqualTo("boom");
        assertThat(status.durationMillis()).isEqualTo(5L);
    }
}
