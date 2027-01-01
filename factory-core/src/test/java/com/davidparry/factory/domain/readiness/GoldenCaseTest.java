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

    @Test
    void aCitedCriterionIdMayBeFollowedByItsTextButMustMatchTheWholeId() {
        GoldenCase ready = new GoldenCase("ready", "AC-1: the charge is in EUR.",
                ReadinessStatus.READY, List.of("AC-1"));

        assertThat(ready.satisfiedBy(verdict(ReadinessStatus.READY, "AC-1: the charge is in EUR"))).isTrue();
        assertThat(ready.satisfiedBy(verdict(ReadinessStatus.READY, "AC-10: the charge is in EUR"))).isFalse();
        assertThat(ready.satisfiedBy(verdict(ReadinessStatus.READY, "Not AC-1: the charge is in EUR"))).isFalse();
    }

    @Test
    void aRenumberedCaseMovesEveryCriterionIdItNamesAndKeepsItsStatus() {
        GoldenCase ready = new GoldenCase("ready", "Must charge in EUR. AC-1: the charge is in EUR. AC-12: a receipt."
                + " MAC-1 and AC-1x are not ids.", ReadinessStatus.READY, List.of("AC-1", "AC-12"));

        GoldenCase moved = ready.renumbered(40);

        assertThat(moved.name()).isEqualTo("ready-renumbered-40");
        assertThat(moved.requirements()).isEqualTo("Must charge in EUR. AC-41: the charge is in EUR. AC-52: a receipt."
                + " MAC-1 and AC-1x are not ids.");
        assertThat(moved.requiredCitations()).containsExactly("AC-41", "AC-52");
        assertThat(moved.status()).isEqualTo(ReadinessStatus.READY);
        assertThat(moved.satisfiedBy(verdict(ReadinessStatus.READY, "AC-1"))).isFalse();
        assertThat(new GoldenCase("vague", "Charge the card.", ReadinessStatus.NEEDS_CLARIFICATION, List.of())
                .renumbered(40).requirements()).isEqualTo("Charge the card.");
    }

    @Test
    void aVariantMovesIdsUp() {
        GoldenCase ready = new GoldenCase("ready", "AC-1: x.", ReadinessStatus.READY, List.of("AC-1"));

        assertThatIllegalArgumentException().isThrownBy(() -> ready.renumbered(0))
                .withMessage("A variant moves the ids up, so its offset is positive, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> ready.renumbered(-3))
                .withMessageEndingWith("not -3");
    }

    private static ReadinessVerdict verdict(ReadinessStatus status, String cited) {
        return new ReadinessVerdict(status, 0.9, List.of(), List.of(cited), "scripted");
    }
}
