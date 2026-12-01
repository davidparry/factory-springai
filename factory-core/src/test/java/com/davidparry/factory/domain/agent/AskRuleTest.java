package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AskRuleTest {

    @Test
    void rulesAreNumberedFromOneAndTellThePacksInboxesUnlessTheyNameTheirOwn() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AskRule(0, new AskCondition.Always(), page(AskKind.REVIEW.outcomes()), null))
                .withMessage("Rules are numbered from 1, not 0");
        assertThat(new AskRule(1, new AskCondition.Failed(), page(List.of(HumanOutcome.PROCEED)), null).inboxes())
                .isEmpty();
    }

    @Test
    void aRuleOffersOnlyItsSidesOutcomesAndAWayForwardBesidesReject() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AskRule(1, new AskCondition.Failed(), page(List.of(HumanOutcome.APPROVE)),
                        List.of()))
                .withMessage("A failed rule offers only [proceed, needs-info, reject]");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AskRule(1, new AskCondition.Always(), page(List.of(HumanOutcome.REJECT)),
                        List.of()))
                .withMessage("A rule needs a way forward besides reject");
    }

    private static HumanPage page(List<HumanOutcome> outcomes) {
        return new HumanPage("page", values -> "<p>page</p>", outcomes, "{\"type\":\"object\"}", "{}");
    }
}
