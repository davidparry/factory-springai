package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

class ProfileCompilerTest {

    private static final String DEFAULTS = "profiles/factory.yml";

    private static final String LEDGER = "profiles/projects/ledger.yml";

    private static final CheckId GUARD = new CheckId("readiness-guard");

    private final ProfileCompiler compiler = new ProfileCompiler();

    @Test
    void theDefaultsAloneAreSettledStrongestKindFirstAndByIdWithinAKind() {
        CompiledProfile profile = this.compiler.compile(new ProfileSource(DEFAULTS, List.of(
                rule("b-brief", RuleKind.PREFERENCE, "Answer briefly."), rule("a-plain", RuleKind.PREFERENCE, "Be plain."),
                hard("guarded", List.of(AgentId.READINESS), List.of(GUARD)),
                rule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion."),
                rule("tone", RuleKind.DEFAULT, "Answer in English."))), List.of());

        assertThat(profile.rules()).extracting(ProfileRule::id)
                .containsExactly("guarded", "cite", "tone", "a-plain", "b-brief");
    }

    @Test
    void theSameRulesGiveTheSameRevisionWhateverOrderTheyWereWrittenIn() {
        ProfileRule tone = rule("tone", RuleKind.DEFAULT, "Answer in English.");
        ProfileRule brief = rule("brief", RuleKind.PREFERENCE, "Answer briefly.");

        CompiledProfile one = this.compiler.compile(new ProfileSource(DEFAULTS, List.of(tone, brief)), List.of());
        CompiledProfile other = this.compiler.compile(new ProfileSource(LEDGER, List.of(brief, tone)), List.of());
        CompiledProfile reworded = this.compiler.compile(new ProfileSource(DEFAULTS,
                List.of(tone, rule("brief", RuleKind.PREFERENCE, "Answer very briefly."))), List.of());

        assertThat(one).isEqualTo(other).hasSameHashCodeAs(other).isNotEqualTo(reworded);
        assertThat(one.revision()).isEqualTo(other.revision()).hasSize(64);
        assertThat(reworded.revision()).isNotEqualTo(one.revision());
    }

    @Test
    void anOverlayAddsRulesAndReplacesADefaultOrAPreferenceWithItsOwn() {
        ProfileSource defaults = new ProfileSource(DEFAULTS, List.of(rule("tone", RuleKind.DEFAULT, "Answer in English."),
                rule("brief", RuleKind.PREFERENCE, "Answer briefly.")));
        ProfileSource overlay = new ProfileSource(LEDGER, List.of(rule("tone", RuleKind.PREFERENCE, "Answer in French."),
                rule("minor-units", RuleKind.DEFAULT, "State amounts in minor units.")));

        CompiledProfile profile = this.compiler.compile(defaults, List.of(overlay));

        assertThat(profile.rules()).extracting(ProfileRule::id, ProfileRule::kind, ProfileRule::text).containsExactly(
                tuple("minor-units", RuleKind.DEFAULT, "State amounts in minor units."),
                tuple("brief", RuleKind.PREFERENCE, "Answer briefly."),
                tuple("tone", RuleKind.PREFERENCE, "Answer in French."));
    }

    @Test
    void anOverlayMayRestateAMustRuleAsStronglyOrMoreStrongly() {
        ProfileSource defaults = new ProfileSource(DEFAULTS, List.of(
                hard("guarded", List.of(AgentId.READINESS), List.of(GUARD)),
                new ProfileRule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion.", List.of(AgentId.READINESS),
                        null)));
        ProfileSource overlay = new ProfileSource(LEDGER, List.of(
                hard("guarded", List.of(), List.of(GUARD, ToolContract.CHECK)),
                hard("cite", List.of(AgentId.READINESS, AgentId.TRACEABILITY), List.of(GUARD))));

        CompiledProfile profile = this.compiler.compile(defaults, List.of(overlay));

        assertThat(profile.rules()).extracting(ProfileRule::id, ProfileRule::kind, ProfileRule::agents).containsExactly(
                tuple("cite", RuleKind.HARD_CONSTRAINT, List.of(AgentId.READINESS, AgentId.TRACEABILITY)),
                tuple("guarded", RuleKind.HARD_CONSTRAINT, List.of()));
    }

    @Test
    void everyRuleThatWeakensAMustRuleOrIsWrittenTwiceIsNamedInOneFailure() {
        ProfileSource defaults = new ProfileSource(DEFAULTS, List.of(
                hard("kind-kept", List.of(AgentId.READINESS), List.of(GUARD)),
                hard("agents-kept", List.of(AgentId.READINESS, AgentId.TRACEABILITY), List.of(GUARD)),
                hard("checks-kept", List.of(AgentId.READINESS), List.of(GUARD, ToolContract.CHECK)),
                hard("everyone", List.of(), List.of(GUARD)),
                rule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion.")));
        ProfileSource overlay = new ProfileSource(LEDGER, List.of(
                rule("kind-kept", RuleKind.DEFAULT, "Usually guarded."),
                hard("agents-kept", List.of(AgentId.READINESS), List.of(GUARD)),
                hard("checks-kept", List.of(AgentId.READINESS), List.of(GUARD)),
                hard("everyone", List.of(AgentId.READINESS), List.of(GUARD)),
                rule("cite", RuleKind.PREFERENCE, "Cite a criterion if you like."),
                rule("tone", RuleKind.DEFAULT, "Answer in English."),
                rule("tone", RuleKind.DEFAULT, "Answer in French.")));

        assertThatIllegalStateException().isThrownBy(() -> this.compiler.compile(defaults, List.of(overlay)))
                .withMessage("The profile has rules that conflict: "
                        + "rule 'tone' is written twice in profiles/projects/ledger.yml; "
                        + "rule 'kind-kept' in profiles/projects/ledger.yml weakens the hard constraint in profiles/factory.yml; "
                        + "rule 'agents-kept' in profiles/projects/ledger.yml weakens the hard constraint in profiles/factory.yml; "
                        + "rule 'checks-kept' in profiles/projects/ledger.yml weakens the hard constraint in profiles/factory.yml; "
                        + "rule 'everyone' in profiles/projects/ledger.yml weakens the hard constraint in profiles/factory.yml; "
                        + "rule 'cite' in profiles/projects/ledger.yml weakens the required procedure in profiles/factory.yml");
    }

    @Test
    void aMustRuleAnOverlayAddedIsKeptByTheOverlaysAfterIt() {
        ProfileSource ledger = new ProfileSource(LEDGER, List.of(hard("balanced", List.of(), List.of(GUARD))));
        ProfileSource later = new ProfileSource("profiles/projects/ledger-eu.yml",
                List.of(rule("balanced", RuleKind.DEFAULT, "Balance where you can.")));
        ProfileSource twice = new ProfileSource(DEFAULTS, List.of(rule("tone", RuleKind.DEFAULT, "One."),
                rule("tone", RuleKind.DEFAULT, "Two.")));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.compiler.compile(ProfileSource.empty(DEFAULTS), List.of(ledger, later)))
                .withMessage("The profile has rules that conflict: rule 'balanced' in profiles/projects/ledger-eu.yml "
                        + "weakens the hard constraint in profiles/projects/ledger.yml");
        assertThatIllegalStateException().isThrownBy(() -> this.compiler.compile(twice, List.of()))
                .withMessage("The profile has rules that conflict: rule 'tone' is written twice in profiles/factory.yml");
    }

    @Test
    void theCompilerIsGivenItsSources() {
        assertThatNullPointerException().isThrownBy(() -> this.compiler.compile(null, List.of())).withMessage("defaults");
        assertThatNullPointerException().isThrownBy(() -> this.compiler.compile(ProfileSource.empty(DEFAULTS), null))
                .withMessage("overlays");
    }

    private static ProfileRule rule(String id, RuleKind kind, String text) {
        return new ProfileRule(id, kind, text, null, null);
    }

    private static ProfileRule hard(String id, List<AgentId> agents, List<CheckId> checks) {
        return new ProfileRule(id, RuleKind.HARD_CONSTRAINT, "Enforced by code.", agents, checks);
    }
}
