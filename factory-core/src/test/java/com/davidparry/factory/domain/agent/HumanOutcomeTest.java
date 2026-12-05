package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HumanOutcomeTest {

    @Test
    void anOutcomeIsReadFromItsCodeInAnyCaseAndNothingSpellsNone() {
        assertThat(HumanOutcome.of(" NEEDS_INFO ")).contains(HumanOutcome.NEEDS_INFO);
        assertThat(HumanOutcome.of("maybe")).isEmpty();
        assertThat(HumanOutcome.of(null)).isEmpty();
    }
}
