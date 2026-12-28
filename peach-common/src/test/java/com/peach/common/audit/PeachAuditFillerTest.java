package com.peach.common.audit;

import com.peach.common.PeachDO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证审计字段在写入时的填充行为。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class PeachAuditFillerTest {

    /**
     * 验证审计填充拒绝空参数并提供明确提示。
     */
    @Test
    void shouldRejectNullArgumentsWithReadableMessage() {
        assertThatThrownBy(() -> PeachAuditFiller.fillCreate(null, new AuditSnapshot("u", "o")))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("entity must not be null");

        assertThatThrownBy(() -> PeachAuditFiller.fillCreate(new PeachDO(), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("snapshot must not be null");
    }
}
