package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.TextDigest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

class CompiledProfileTest {

    private static final CheckId GUARD = new CheckId("readiness-guard");

    @Test
    void anEmptyProfileAddsNothingToAnyAgent() {
        CompiledProfile empty = CompiledProfile.empty();

        assertThat(empty.rules()).isEmpty();
        assertThat(empty.instructionsFor(AgentId.READINESS)).isEmpty();
        assertThat(empty.checksFor(AgentId.READINESS)).isEmpty();
        assertThat(empty.revision()).isEqualTo(TextDigest.sha256(""));
        assertThat(empty).isEqualTo(new CompiledProfile(List.of())).hasSameHashCodeAs(new CompiledProfile(List.of()))
                .isNotEqualTo(empty.revision())
                .hasToString("CompiledProfile[rules=0, revision=" + empty.revision() + "]");
    }

    @Test
    void anAgentIsSentTheRulesForItStrongestFirstUnderOneHeading() {
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("brief", RuleKind.PREFERENCE, "Answer briefly.", List.of(AgentId.TRACEABILITY), null),
                new ProfileRule("tone", RuleKind.DEFAULT, "Answer in English.", null, null),
                new ProfileRule("guarded", RuleKind.HARD_CONSTRAINT, "Cite the criteria.", List.of(AgentId.READINESS),
                        List.of(GUARD)),
                new ProfileRule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion.",
                        List.of(AgentId.READINESS), null)));

        assertThat(profile.instructionsFor(AgentId.READINESS))
                .isEqualTo("## Profile\n- Required: Cite every criterion.\n- Default: Answer in English.");
        assertThat(profile.instructionsFor(AgentId.TRACEABILITY))
                .isEqualTo("## Profile\n- Default: Answer in English.\n- Preference: Answer briefly.");
        assertThat(profile).hasToString("CompiledProfile[rules=4, revision=" + profile.revision() + "]");
    }

    @Test
    void anAgentWhoseOnlyRulesAreHardConstraintsIsSentNothing() {
        CompiledProfile profile = new CompiledProfile(List.of(new ProfileRule("guarded", RuleKind.HARD_CONSTRAINT,
                "Cite the criteria.", List.of(AgentId.READINESS), List.of(GUARD))));

        assertThat(profile.instructionsFor(AgentId.READINESS)).isEmpty();
        assertThat(profile.checksFor(AgentId.READINESS)).containsExactly(GUARD);
        assertThat(profile.checksFor(AgentId.TRACEABILITY)).isEmpty();
    }

    @Test
    void anAgentsChecksAreThoseItsRulesNameInIdOrder() {
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("guarded", RuleKind.HARD_CONSTRAINT, "Guarded.", List.of(AgentId.READINESS),
                        List.of(GUARD)),
                new ProfileRule("tools", RuleKind.REQUIRED_PROCEDURE, "Use the tools.", null,
                        List.of(ToolContract.CHECK, GUARD)),
                new ProfileRule("ask", RuleKind.DEFAULT, "Ask a human.", List.of(AgentId.TRACEABILITY),
                        List.of(HumanRules.CHECK))));

        assertThat(profile.checksFor(AgentId.READINESS)).containsExactly(GUARD, ToolContract.CHECK);
        assertThat(profile.checksFor(AgentId.TRACEABILITY)).containsExactly(HumanRules.CHECK, GUARD,
                ToolContract.CHECK);
    }

    @Test
    void everyRuleForAnAgentNoPackDefinesIsNamed() {
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("first", RuleKind.DEFAULT, "One.", List.of(AgentId.READINESS, new AgentId("ghost")),
                        null),
                new ProfileRule("second", RuleKind.DEFAULT, "Two.", List.of(new AgentId("phantom")), null),
                new ProfileRule("third", RuleKind.DEFAULT, "Three.", null, null)));

        assertThatIllegalStateException().isThrownBy(() -> profile.requireKnownAgents(List.of(AgentId.READINESS)))
                .withMessage("The profile is for agents no pack defines: rule 'first' names agent 'ghost'; "
                        + "rule 'second' names agent 'phantom'");
        assertThatNoException().isThrownBy(() -> profile.requireKnownAgents(
                List.of(AgentId.READINESS, new AgentId("ghost"), new AgentId("phantom"))));
    }

    @Test
    void theRevisionChangesWithEveryFieldOfARule() {
        ProfileRule rule = new ProfileRule("tone", RuleKind.DEFAULT, "Answer in English.", List.of(AgentId.READINESS),
                List.of(GUARD));
        String revision = new CompiledProfile(List.of(rule)).revision();

        assertThat(List.of(
                new ProfileRule("voice", RuleKind.DEFAULT, "Answer in English.", List.of(AgentId.READINESS),
                        List.of(GUARD)),
                new ProfileRule("tone", RuleKind.PREFERENCE, "Answer in English.", List.of(AgentId.READINESS),
                        List.of(GUARD)),
                new ProfileRule("tone", RuleKind.DEFAULT, "Answer in English.", null, List.of(GUARD)),
                new ProfileRule("tone", RuleKind.DEFAULT, "Answer in English.", List.of(AgentId.READINESS), null),
                new ProfileRule("tone", RuleKind.DEFAULT, "Answer in French.", List.of(AgentId.READINESS),
                        List.of(GUARD))))
                .extracting(changed -> new CompiledProfile(List.of(changed)).revision())
                .doesNotContain(revision)
                .doesNotHaveDuplicates();
    }
}
