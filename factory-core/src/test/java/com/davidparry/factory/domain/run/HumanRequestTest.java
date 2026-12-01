package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class HumanRequestTest {

    @Test
    void aFailureRequestWaitsForADecisionAndFillsTheTextItWasNotGiven() {
        HumanRequest request = request(List.of("proceed", "reject"), 1_000, 2_000);

        assertThat(request.review()).isFalse();
        assertThat(request.waitingReason()).isEqualTo("awaiting-decision");
        assertThat(request.reason()).isEmpty();
        assertThat(request.title()).isEmpty();
        assertThat(request.contentHtml()).isEmpty();
        assertThat(request.ui()).isEqualTo("{}");
        assertThat(request.inboxes()).isEmpty();
        assertThat(request).hasToString("HumanRequest[id=request-1, agent=design.components, "
                + "step=design.components#1, kind=failure, rule=failed, position=1, reason=, tries=3]");
    }

    @Test
    void aRequestOffersAnOutcomeAndExpiresAfterItOpens() {
        assertThatIllegalArgumentException().isThrownBy(() -> request(null, 1_000, 2_000))
                .withMessage("A request offers at least one outcome");
        assertThatIllegalArgumentException().isThrownBy(() -> request(List.of("proceed"), 2_000, 2_000))
                .withMessage("A request expires after it opens");
        assertThatIllegalArgumentException().isThrownBy(() -> request(List.of("proceed"), -1, 2_000))
                .withMessage("A request expires after it opens");
    }

    private static HumanRequest request(List<String> outcomes, long opened, long expires) {
        return new HumanRequest("request-1", "design.components", "design.components#1", "failure", "failed", 1,
                null, 3, 7, null, null, "{\"type\":\"object\"}", null, outcomes, null, opened, expires);
    }
}
