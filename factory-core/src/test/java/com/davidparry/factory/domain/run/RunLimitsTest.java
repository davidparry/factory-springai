package com.davidparry.factory.domain.run;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RunLimitsTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    @Test
    void aRunIsAllowedAtLeastOneStepTokenRoundAndQuestion() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(0, 1, MINUTE, 1, 1, List.of()))
                .withMessageContaining("at least one step, token, round and question");
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(1, 0, MINUTE, 1, 1, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(1, 1, MINUTE, 0, 1, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(1, 1, MINUTE, 1, 0, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(1, 1, MINUTE, 1, 1, List.of(), 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(1, 1, MINUTE, 1, 1, List.of(), 1, 0));
    }

    @Test
    void aRunNeedsTimeToRun() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RunLimits(1, 1, Duration.ZERO, 1, 1, List.of()))
                .withMessageContaining("positive maximum duration");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RunLimits(1, 1, Duration.ofSeconds(-1), 1, 1, List.of()));
    }

    @Test
    void noSlicesToPromoteMeansNone() {
        assertThat(new RunLimits(1, 1, MINUTE, 1, 1, null).promoteSlices()).isEmpty();
        assertThat(RunLimits.defaults().promoteSlices()).containsExactly("prior-qa");
    }

    @Test
    void aWaitingRunAsksFiveQuestionsARoundByDefault() {
        assertThat(RunLimits.defaults().maxQuestions()).isEqualTo(5);
    }

    @Test
    void aRunGetsTwoReviewRoundsUnlessItsLimitsSayOtherwise() {
        assertThat(RunLimits.defaults().maxReviewRounds()).isEqualTo(2);
        assertThat(new RunLimits(1, 1, MINUTE, 1, 1, List.of()).maxReviewRounds()).isEqualTo(RunLimits.REVIEW_ROUNDS);
        assertThat(new RunLimits(1, 1, MINUTE, 1, 1, List.of(), 1).maxReviewRounds()).isEqualTo(1);
    }

    @Test
    void aRunGetsTwoDesignReviewRoundsUnlessItsLimitsSayOtherwise() {
        assertThat(RunLimits.defaults().maxDesignReviewRounds()).isEqualTo(2);
        assertThat(new RunLimits(1, 1, MINUTE, 1, 1, List.of()).maxDesignReviewRounds())
                .isEqualTo(RunLimits.DESIGN_REVIEW_ROUNDS);
        assertThat(new RunLimits(1, 1, MINUTE, 1, 1, List.of(), 3).maxDesignReviewRounds())
                .isEqualTo(RunLimits.DESIGN_REVIEW_ROUNDS);
        assertThat(new RunLimits(1, 1, MINUTE, 1, 1, List.of(), 3, 1).maxDesignReviewRounds()).isEqualTo(1);
    }

    @Test
    void theDefaultStepsLeaveRoomForDeliveryAndTestRework() {
        assertThat(RunLimits.defaults().maxSteps()).as("22 through RED review, 3 delivery rounds and 2 rounds of rework")
                .isEqualTo(40);
        assertThat(RunLimits.defaults().maxTokens()).as("an assured live run spent 599041 tokens before implementation")
                .isEqualTo(1_200_000);
    }
}
