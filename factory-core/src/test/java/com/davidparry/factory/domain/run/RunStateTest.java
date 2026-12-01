package com.davidparry.factory.domain.run;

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
    }

    private static RunState state(long started, long updated, long tokens, int steps) {
        return new RunState(RunStatus.RUNNING, null, null, null, started, updated, tokens, steps);
    }
}
