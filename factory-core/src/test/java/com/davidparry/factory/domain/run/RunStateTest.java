package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RunStateTest {

    @Test
    void timesRunForwardAndCountsAreNeverNegative() {
        assertThatIllegalArgumentException().isThrownBy(() -> state(-1, 0, 0, 0))
                .withMessageContaining("ordered times and non-negative counts");
        assertThatIllegalArgumentException().isThrownBy(() -> state(10, 5, 0, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> state(0, 0, -1, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> state(0, 0, 0, -1));
    }

    @Test
    void noContextsMeansNone() {
        assertThat(state(0, 0, 0, 0).contexts()).isEmpty();
        assertThat(state(0, 0, 0, 0).publishTo()).isEmpty();
        assertThat(new RunState(RunStatus.RUNNING, null, null, null, 0, 0, 0, 0, null).publishTo()).isEmpty();
    }

    @Test
    void aStateKeepsTheContextsItsRunAskedToPublishTo() {
        RunState state = new RunState(RunStatus.RUNNING, null, null, List.of("factory"), 0, 0, 0, 0,
                List.of("project:ledger"));

        assertThat(state.publishTo()).containsExactly("project:ledger");
    }

    @Test
    void onlyARunWaitingForItsVerdictsAnswersAwaitsAnswers() {
        assertThat(waiting(RunState.AWAITING_ANSWERS).awaitingAnswers()).isTrue();
        assertThat(waiting("awaiting-review").awaitingAnswers()).isFalse();
        assertThat(state(0, 0, 0, 0).awaitingAnswers()).isFalse();
    }

    private static RunState waiting(String reason) {
        return new RunState(RunStatus.WAITING, reason, null, null, 0, 0, 0, 1);
    }

    private static RunState state(long started, long updated, long tokens, int steps) {
        return new RunState(RunStatus.RUNNING, null, null, null, started, updated, tokens, steps);
    }
}
