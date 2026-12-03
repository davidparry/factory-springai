package com.davidparry.factory.config;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.human.Inbox;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.run.HumanNotice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

class HitlConfigTest {

    private static final Map<String, Inbox> INBOXES = Map.of("team", inbox("team"), "audit", inbox("audit"));

    @Test
    void theLinkBaseDefaultsToTheLocalPageAndListsAreNeverNull() {
        HitlProperties properties = new HitlProperties(" ", null, null, null);

        assertThat(properties.linkBase()).isEqualTo("http://localhost:5174/r");
        assertThat(properties.defaultInboxes()).isEmpty();
        assertThat(properties.inboxes()).isEmpty();
        assertThat(properties.sweepEvery()).isEqualTo(Duration.ofMinutes(1));
        assertThat(new HitlProperties(" https://hitl.example.test/r ", List.of(), Map.of(), Duration.ofSeconds(5))
                .linkBase()).isEqualTo("https://hitl.example.test/r");
    }

    @Test
    void everyRuleReachesAnInboxThatExists() {
        HumanRulebook rules = HumanRulebook.of(Map.of(AgentId.DESIGN_COMPONENTS,
                new HumanRules(List.of(rule(1, List.of()), rule(2, List.of("audit"))), List.of("team"), null, 2)));

        assertThatNoException().isThrownBy(() -> HitlConfig.check(properties(List.of()), rules, INBOXES));
        assertThatNoException().isThrownBy(() -> HitlConfig.check(properties(List.of("team")), HumanRulebook.none(),
                INBOXES));
    }

    @Test
    void aRuleThatReachesNobodyOrAnUnknownInboxStopsStartup() {
        HumanRulebook rules = HumanRulebook.of(Map.of(AgentId.DESIGN_COMPONENTS,
                new HumanRules(List.of(rule(1, List.of()), rule(2, List.of("pager"))), List.of(), null, 2)));

        assertThatIllegalStateException().isThrownBy(() -> HitlConfig.check(properties(List.of("gone")), rules,
                INBOXES)).withMessage("factory.hitl.default-inboxes names gone, which factory.hitl.inboxes does not have;"
                        + " Agent pack 'design.components' human.ask[2] names inbox pager, which factory.hitl.inboxes"
                        + " does not have");
        assertThatIllegalStateException().isThrownBy(() -> HitlConfig.check(properties(List.of()), rules, INBOXES))
                .withMessageStartingWith("Agent pack 'design.components' human.ask[1] reaches nobody; give it or its"
                        + " pack a notify list, or set factory.hitl.default-inboxes");
    }

    private static HitlProperties properties(List<String> defaults) {
        return new HitlProperties("https://hitl.example.test/r", defaults, Map.of(), null);
    }

    private static AskRule rule(int position, List<String> inboxes) {
        AskCondition when = position == 1 ? new AskCondition.Always() : new AskCondition.Failed();
        AskKind kind = when.kind();
        return new AskRule(position, when, new HumanPage("{{step}}", values -> "<p></p>", kind.outcomes(),
                "{\"type\":\"object\"}", "{}"), inboxes);
    }

    private static Inbox inbox(String name) {
        return new Inbox() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String type() {
                return "memory";
            }

            @Override
            public boolean hears(String event) {
                return true;
            }

            @Override
            public Attempt send(HumanNotice notice, String delivery) {
                return new Attempt.Sent();
            }
        };
    }
}
