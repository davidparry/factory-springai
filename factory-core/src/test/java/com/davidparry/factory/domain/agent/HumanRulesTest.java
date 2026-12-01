package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class HumanRulesTest {

    private static final HumanPage REVIEW_PAGE = new HumanPage("page", values -> "<p>page</p>",
            AskKind.REVIEW.outcomes(), "{\"type\":\"object\"}", "{}");

    private static final AskRule ALWAYS = new AskRule(1, new AskCondition.Always(), REVIEW_PAGE, List.of());

    @Test
    void rulesLeftOutAreEmptyAndAnExpiryLeftOutIsTheDefault() {
        HumanRules rules = new HumanRules(null, null, null, 0);

        assertThat(rules.isEmpty()).isTrue();
        assertThat(rules.inboxes()).isEmpty();
        assertThat(rules.expires()).isEqualTo(HumanRules.DEFAULT_EXPIRES);
    }

    @Test
    void rulesNeedAPositiveExpiryRerunsOfZeroOrMoreAndNumbersInOrder() {
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanRules(List.of(), List.of(), Duration.ZERO, 2))
                .withMessage("A request needs a positive expiry");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new HumanRules(List.of(), List.of(), Duration.ofHours(-1), 2))
                .withMessage("A request needs a positive expiry");
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanRules(List.of(), List.of(), null, -1))
                .withMessage("max-reruns cannot be negative");
        AskRule second = new AskRule(2, new AskCondition.Always(), REVIEW_PAGE, List.of());
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanRules(List.of(second), List.of(), null, 2))
                .withMessage("Rule 1 is numbered 2");
    }

    @Test
    void aRuleIsFoundByItsPositionFromOne() {
        HumanRules rules = new HumanRules(List.of(ALWAYS), List.of("team"), null, 2);

        assertThat(rules.rule(1)).isSameAs(ALWAYS);
        assertThatIllegalArgumentException().isThrownBy(() -> rules.rule(0)).withMessage("There is no rule 0");
        assertThatIllegalArgumentException().isThrownBy(() -> rules.rule(2)).withMessage("There is no rule 2");
    }
}
