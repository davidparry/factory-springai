package com.davidparry.factory.domain.readiness;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class GoldenCaseTest {

    @Test
    void aCaseNeedsANameAndCitesNothingUnlessToldTo() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new GoldenCase(null, "REQ-1", ReadinessStatus.READY, List.of()))
                .withMessage("A golden case needs a name");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new GoldenCase(" ", "REQ-1", ReadinessStatus.READY, List.of()))
                .withMessage("A golden case needs a name");
        assertThat(new GoldenCase("bare", "REQ-1", ReadinessStatus.READY, null).requiredCitations()).isEmpty();
    }

    @Test
    void onlyAVerdictWithTheCasesStatusAndEveryCitationSatisfiesIt() {
        GoldenCase ready = new GoldenCase("ready", "REQ-1", ReadinessStatus.READY, List.of("AC-1"));

        assertThat(ready.satisfiedBy(null)).isFalse();
        assertThat(ready.satisfiedBy(verdict(ReadinessStatus.NEEDS_CLARIFICATION, "AC-1"))).isFalse();
        assertThat(ready.satisfiedBy(verdict(ReadinessStatus.READY, "AC-2"))).isFalse();
        assertThat(ready.satisfiedBy(verdict(ReadinessStatus.READY, "AC-1"))).isTrue();
    }

    private static ReadinessVerdict verdict(ReadinessStatus status, String cited) {
        return new ReadinessVerdict(status, 0.9, List.of(), List.of(cited), "scripted");
    }
}
