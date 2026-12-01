package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AttemptContextTest {

    private static final StepKey STEP = new StepKey("readiness#1");

    @Test
    void attemptsAreNumberedFromOne() {
        assertThat(AttemptContext.first(STEP).number()).isEqualTo(1);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AttemptContext(STEP, 0, null, null, null, new AttemptReport()))
                .withMessageContaining("numbered from 1");
    }
}
