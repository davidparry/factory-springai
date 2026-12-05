package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class StepHistoryTest {

    private static final StepKey STEP = new StepKey("readiness#1");

    @Test
    void failuresCannotOutnumberAttempts() {
        assertThatIllegalArgumentException().isThrownBy(() -> new StepHistory(1, 2, Map.of(), null, null))
                .withMessageContaining("failures <= attempts");
        assertThatIllegalArgumentException().isThrownBy(() -> new StepHistory(-1, 0, Map.of(), null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new StepHistory(1, -1, Map.of(), null, null));
        assertThat(new StepHistory(0, 0, null, null, null).retriesUsed()).isEmpty();
    }

    @Test
    void attemptsBeforeASendBackCannotBeNegative() {
        assertThatIllegalArgumentException().isThrownBy(() -> StepHistory.since(List.of(), -1))
                .withMessage("Earlier attempts cannot be negative");
        assertThat(StepHistory.since(List.of(), 2).attempts()).isEqualTo(2);
    }

    @Test
    void aSuccessClearsTheFailuresBeforeIt() {
        StepFailure slow = new StepFailure.Transient(ReasonCode.TIMEOUT, "the call timed out");
        StepFailure malformed = new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "no verdict");

        StepHistory history = StepHistory.of(List.of(
                StepAttempt.failed(attempt(1), AgentId.READINESS, slow),
                StepAttempt.succeeded(attempt(2), AgentId.READINESS, "String", "READY"),
                StepAttempt.failed(attempt(3), AgentId.READINESS, malformed)));

        assertThat(history.attempts()).isEqualTo(3);
        assertThat(history.consecutiveFailures()).isEqualTo(1);
        assertThat(history.retriesUsed()).containsOnlyKeys(malformed.kind());
        assertThat(history.lastFailure().reason()).isEqualTo(malformed.reason());
    }

    private static AttemptContext attempt(int number) {
        return new AttemptContext(STEP, number, null, null, null, new AttemptReport());
    }
}
