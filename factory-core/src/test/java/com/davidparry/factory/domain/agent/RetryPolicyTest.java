package com.davidparry.factory.domain.agent;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RetryPolicyTest {

    private static final Duration SECOND = Duration.ofSeconds(1);

    @Test
    void countsCannotBeNegativeAndOneFailureIsAllowedBeforeEscalating() {
        assertThatIllegalArgumentException().isThrownBy(() -> policy(-1, 1, SECOND, 2.0, SECOND))
                .withMessageContaining("Retry counts");
        assertThatIllegalArgumentException().isThrownBy(() -> policy(1, 0, SECOND, 2.0, SECOND))
                .withMessageContaining("At least one failure");
    }

    @Test
    void backoffNeverShrinksAndTheDeadlineIsPositive() {
        assertThatIllegalArgumentException().isThrownBy(() -> policy(1, 1, SECOND, 0.5, SECOND))
                .withMessageContaining("Backoff");
        assertThatIllegalArgumentException().isThrownBy(() -> policy(1, 1, SECOND.negated(), 2.0, SECOND));
        assertThatIllegalArgumentException().isThrownBy(() -> policy(1, 1, SECOND, 2.0, Duration.ZERO))
                .withMessageContaining("deadline");
    }

    @Test
    void eachRetryCountTheLongestBackoffAndTheDeadlineAreCheckedOnTheirOwn() {
        Duration eight = Duration.ofSeconds(8);

        assertThatIllegalArgumentException().isThrownBy(() -> new RetryPolicy(1, -1, 1, 1, SECOND, 2.0, eight, SECOND))
                .withMessageContaining("Retry counts");
        assertThatIllegalArgumentException().isThrownBy(() -> new RetryPolicy(1, 1, -1, 1, SECOND, 2.0, eight, SECOND))
                .withMessageContaining("Retry counts");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RetryPolicy(1, 1, 1, 1, SECOND, 2.0, eight.negated(), SECOND))
                .withMessageContaining("Backoff");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RetryPolicy(1, 1, 1, 1, SECOND, 2.0, eight, SECOND.negated()))
                .withMessageContaining("deadline");
    }

    @Test
    void aFatalFailureIsNeverRetriedOrWaitedFor() {
        StepFailure fatal = new StepFailure.Fatal(ReasonCode.REJECTED, "the provider refused the call");

        assertThat(RetryPolicy.defaults().retriesFor(fatal)).isZero();
        assertThat(RetryPolicy.defaults().backoffBefore(fatal, 1)).isZero();
    }

    private static RetryPolicy policy(int retries, int maxFailures, Duration backoff, double multiplier,
            Duration deadline) {
        return new RetryPolicy(retries, retries, retries, maxFailures, backoff, multiplier, Duration.ofSeconds(8),
                deadline);
    }
}
