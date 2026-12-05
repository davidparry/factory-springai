package com.davidparry.factory.domain.readiness;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class OpenQuestionsTest {

    @Test
    void aFirstRoundAsksItsMissingItemsInOrderUpToTheLimit() {
        List<ReadinessVerdict> rounds = List.of(unclear("retention period", "owner", "archive format"));

        assertThat(OpenQuestions.of(rounds, 5)).containsExactly("retention period", "owner", "archive format");
        assertThat(OpenQuestions.of(rounds, 2)).containsExactly("retention period", "owner");
    }

    @Test
    void anItemAnEarlierRoundAskedIsNotAskedAgainWhateverItsCaseAndSpacing() {
        List<ReadinessVerdict> rounds = List.of(unclear("retention period"),
                unclear("  Retention   PERIOD ", "who may delete records"));

        assertThat(OpenQuestions.of(rounds, 5)).containsExactly("who may delete records");
    }

    @Test
    void anItemARoundLeftOutAtTheLimitIsAskedWhenALaterVerdictListsItAgain() {
        List<ReadinessVerdict> rounds = List.of(unclear("retention period", "owner", "archive format"),
                unclear("archive format", "owner"));

        assertThat(OpenQuestions.of(rounds, 2)).containsExactly("archive format");
    }

    @Test
    void aRoundAsksEachItemOnceAndNoBlankOne() {
        List<ReadinessVerdict> rounds = List.of(unclear("owner", " ", "Owner", " legal hold "));

        assertThat(OpenQuestions.of(rounds, 5)).containsExactly("owner", "legal hold");
    }

    @Test
    void noRoundsAndAVerdictWithNothingMissingAskNothing() {
        assertThat(OpenQuestions.of(List.of(), 5)).isEmpty();
        assertThat(OpenQuestions.of(List.of(new ReadinessVerdict(ReadinessStatus.READY, 0.9, null,
                List.of("AC-1"), "cited")), 5)).isEmpty();
    }

    @Test
    void aRoundAsksAtLeastOneQuestion() {
        assertThatIllegalArgumentException().isThrownBy(() -> OpenQuestions.of(List.of(), 0))
                .withMessage("A round asks at least one question");
    }

    private static ReadinessVerdict unclear(String... missing) {
        return new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4, List.of(missing), List.of(), "unclear");
    }
}
