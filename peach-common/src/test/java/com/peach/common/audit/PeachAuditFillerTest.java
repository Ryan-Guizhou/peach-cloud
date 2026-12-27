package com.peach.common.audit;

import com.peach.common.PeachDO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeachAuditFillerTest {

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
