package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class HumanDecisionTest {

    @Test
    void aDecisionFillsTheTextItWasNotGivenAndNeedsATime() {
        HumanDecision decision = new HumanDecision("request-1", "design.components#1", "approve", null, null, 0,
                null, null, null);

        assertThat(decision.note()).isEmpty();
        assertThat(decision.answer()).isEqualTo("{}");
        assertThat(decision.idempotencyKey()).isEmpty();
        assertThat(decision.fingerprint()).isEmpty();
        assertThat(decision.by()).isEmpty();
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanDecision("request-1", "design.components#1",
                "approve", "", "{}", -1, "key", "print", "inbox:team")).withMessage("A decision needs a time");
    }

    @Test
    void aDecisionsStringNamesWhoItCameThroughAndLeavesOutThePersonsWords() {
        HumanDecision decision = new HumanDecision("request-1", "design.components#1", "needs-info",
                "Use the EU region", "{\"comment\":\"Use the EU region\"}", 5, "key", "print", "person:alice");

        assertThat(decision).hasToString("HumanDecision[request=request-1, step=design.components#1, "
                + "outcome=needs-info, by=person:alice]");
    }
}
