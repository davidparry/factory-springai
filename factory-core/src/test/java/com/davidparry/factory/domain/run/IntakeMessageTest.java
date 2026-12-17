package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class IntakeMessageTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    @Test
    void anOwnerIsTrimmedAndABlankOneIsNone() {
        assertThat(message(" Ada Lovelace ").owner()).isEqualTo("Ada Lovelace");
        assertThat(message("  ").owner()).isNull();
        assertThat(message(null).owner()).isNull();
    }

    @Test
    void missingTextAndContextsAreEmpty() {
        IntakeMessage message = new IntakeMessage(WORK, IntakeMessage.Kind.ANSWER, null, null);

        assertThat(message.text()).isEmpty();
        assertThat(message.contexts()).isEmpty();
        assertThat(message.application()).isEmpty();
        assertThat(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.", List.of(), null, null,
                "  /tmp/ledger  ").application()).isEqualTo("/tmp/ledger");
        assertThat(message.publishTo()).isEmpty();
    }

    @Test
    void aStartMayNameTheContextsToPublishTo() {
        IntakeMessage message = new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.",
                List.of("factory"), null, null, null, List.of("project:ledger"));

        assertThat(message.publishTo()).containsExactly("project:ledger");
    }

    private static IntakeMessage message(String owner) {
        return new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.", List.of(), owner, RiskTier.LOW);
    }
}
