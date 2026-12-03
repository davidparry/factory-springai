package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class RunResultTest {

    @Test
    void aResultReadsItsStatusAndReasonFromTheRunsState() {
        RunResult result = new RunResult(new RunState(RunStatus.ESCALATED, "prompt-injection", "screen", null, 0, 0,
                0, 1), 1);

        assertThat(result.status()).isEqualTo(RunStatus.ESCALATED);
        assertThat(result.reason()).isEqualTo("prompt-injection");
    }

    @Test
    void aResultNeedsAState() {
        assertThatNullPointerException().isThrownBy(() -> new RunResult(null, 0)).withMessage("state");
    }
}
