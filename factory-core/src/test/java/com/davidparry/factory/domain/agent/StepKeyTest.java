package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class StepKeyTest {

    @Test
    void aKeyIsTrimmedNeverBlankAndAtMost120Characters() {
        assertThat(new StepKey(" readiness#1 ")).hasToString("readiness#1");
        assertThatIllegalArgumentException().isThrownBy(() -> new StepKey(" ")).withMessageContaining("needs a key");
        assertThatIllegalArgumentException().isThrownBy(() -> new StepKey(null)).withMessageContaining("needs a key");
        assertThatIllegalArgumentException().isThrownBy(() -> new StepKey("x".repeat(121)))
                .withMessageContaining("at most 120 characters");
    }

    @Test
    void roundsStartAtOne() {
        assertThat(StepKey.of(AgentId.READINESS, 2)).hasToString("readiness#2");
        assertThatIllegalArgumentException().isThrownBy(() -> StepKey.of(AgentId.READINESS, 0))
                .withMessageContaining("Rounds start at 1");
    }

    @Test
    void aKeyTellsTheRoundItNamesAndOneWhenItNamesNone() {
        assertThat(StepKey.of(AgentId.ARCHITECTURE_REVIEW, 2).round()).isEqualTo(2);
        assertThat(new StepKey("tests.unit#12").round()).isEqualTo(12);
        assertThat(new StepKey("step-a").round()).isEqualTo(1);
        assertThat(new StepKey("tests.unit#").round()).isEqualTo(1);
        assertThat(new StepKey("tests.unit#0").round()).isEqualTo(1);
        assertThat(new StepKey("tests.unit#1x").round()).isEqualTo(1);
        assertThat(new StepKey("tests.unit#" + "9".repeat(10)).round()).as("past an int").isEqualTo(1);
    }
}
