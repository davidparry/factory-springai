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
}
