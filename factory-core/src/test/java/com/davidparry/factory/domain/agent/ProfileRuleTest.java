package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ProfileRuleTest {

    private static final CheckId GUARD = new CheckId("readiness-guard");

    @Test
    void aRuleIsTrimmedAndOneForNoAgentInParticularIsForEveryAgent() {
        ProfileRule rule = new ProfileRule("cite-criteria", RuleKind.DEFAULT, "  Cite the criteria.\n", null, null);

        assertThat(rule.text()).isEqualTo("Cite the criteria.");
        assertThat(rule.agents()).isEmpty();
        assertThat(rule.checks()).isEmpty();
        assertThat(rule.appliesTo(AgentId.READINESS)).isTrue();
        assertThat(rule.appliesTo(AgentId.TRACEABILITY)).isTrue();
    }

    @Test
    void aRuleForNamedAgentsIsForThemAlone() {
        ProfileRule rule = rule(List.of(AgentId.READINESS));

        assertThat(rule.appliesTo(AgentId.READINESS)).isTrue();
        assertThat(rule.appliesTo(AgentId.TRACEABILITY)).isFalse();
    }

    @Test
    void aRuleCoversTheAgentsOfAnotherWhenItIsForAtLeastTheSameOnes() {
        ProfileRule everyone = rule(List.of());
        ProfileRule readiness = rule(List.of(AgentId.READINESS));
        ProfileRule both = rule(List.of(AgentId.READINESS, AgentId.TRACEABILITY));

        assertThat(everyone.coversAgentsOf(readiness)).isTrue();
        assertThat(both.coversAgentsOf(readiness)).isTrue();
        assertThat(readiness.coversAgentsOf(both)).isFalse();
        assertThat(readiness.coversAgentsOf(everyone)).isFalse();
    }

    @Test
    void aHardConstraintNamesTheChecksThatEnforceIt() {
        assertThat(new ProfileRule("guarded", RuleKind.HARD_CONSTRAINT, "Guarded.", null, List.of(GUARD)).checks())
                .containsExactly(GUARD);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ProfileRule("guarded", RuleKind.HARD_CONSTRAINT, "Guarded.", null, null))
                .withMessage("Rule 'guarded' is a hard constraint, so it names the checks that enforce it");
    }

    @Test
    void aRuleNeedsAnIdAKindATextAndEachAgentAndCheckOnce() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ProfileRule(null, RuleKind.DEFAULT, "Text.", null, null))
                .withMessage("A rule id is lowercase words joined by dashes, such as cite-criteria, not 'null'");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ProfileRule("Cite Criteria", RuleKind.DEFAULT, "Text.", null, null))
                .withMessageEndingWith("not 'Cite Criteria'");
        assertThatNullPointerException().isThrownBy(() -> new ProfileRule("x", null, "Text.", null, null))
                .withMessage("kind");
        assertThatIllegalArgumentException().isThrownBy(() -> new ProfileRule("x", RuleKind.DEFAULT, " ", null, null))
                .withMessage("Rule 'x' needs a text");
        assertThatIllegalArgumentException().isThrownBy(() -> new ProfileRule("x", RuleKind.DEFAULT, null, null, null))
                .withMessage("Rule 'x' needs a text");
        assertThatIllegalArgumentException().isThrownBy(() -> rule(List.of(AgentId.READINESS, AgentId.READINESS)))
                .withMessage("Rule 'answer-briefly' lists an agent or a check more than once");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ProfileRule("x", RuleKind.DEFAULT, "Text.", null, List.of(GUARD, GUARD)))
                .withMessage("Rule 'x' lists an agent or a check more than once");
    }

    @Test
    void aSourceWithoutRulesHoldsNone() {
        assertThat(ProfileSource.empty("profiles/factory.yml").rules()).isEmpty();
        assertThat(new ProfileSource("profiles/factory.yml", null)).isEqualTo(ProfileSource.empty("profiles/factory.yml"));
        assertThatNullPointerException().isThrownBy(() -> new ProfileSource(null, List.of())).withMessage("name");
    }

    private static ProfileRule rule(List<AgentId> agents) {
        return new ProfileRule("answer-briefly", RuleKind.PREFERENCE, "Answer briefly.", agents, null);
    }
}
