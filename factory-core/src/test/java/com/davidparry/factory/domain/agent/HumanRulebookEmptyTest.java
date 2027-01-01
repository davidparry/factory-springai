package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HumanRulebookEmptyTest {

    @Test
    void anEmptyHumanBlockIsLeftOut() {
        HumanPage page = new HumanPage("page", values -> "<p>page</p>", AskKind.REVIEW.outcomes(),
                "{\"type\":\"object\"}", "{}");
        HumanRules asking = new HumanRules(List.of(new AskRule(1, new AskCondition.Always(), page, List.of())),
                List.of(), Duration.ofHours(1), 2);
        HumanRulebook book = HumanRulebook.of(Map.of(AgentId.READINESS, HumanRules.none(),
                AgentId.DESIGN_COMPONENTS, asking));

        assertThat(book.all()).containsOnlyKeys(AgentId.DESIGN_COMPONENTS);
        assertThat(book.rules(AgentId.READINESS).isEmpty()).isTrue();
    }
}
