package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ReadPriority;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextCandidateTest {

    @Test
    void aCandidateCostsNoTokensOrMoreButNeverFewer() {
        assertThat(new ContextCandidate("e1", "requirements", "", ReadPriority.PREFERRED, 1, 0).tokens()).isZero();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextCandidate("e1", "requirements", "text", ReadPriority.PREFERRED, 1, -1))
                .withMessage("A candidate cannot cost negative tokens");
    }
}
