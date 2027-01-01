package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AgentPackTest {

    private static final CheckId GUARD = new CheckId("readiness-guard");

    private static final List<CheckId> EVERY_KIND_OF_CHECK = List.of(GUARD, ToolContract.CHECK, HumanRules.CHECK);

    @Test
    void aPackNeedsASystemPromptAndListsEachToolOnce() {
        assertThatIllegalArgumentException().isThrownBy(() -> pack(" ", List.of(), List.of()))
                .withMessageContaining("needs a system prompt");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> pack("You judge.", List.of(), List.of(new ToolId("board"), new ToolId("board"))))
                .withMessageContaining("lists a tool more than once");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You judge.", List.of(),
                        List.of(), List.of(), List.of(), null, null, null, null, null, null, null, null,
                        List.of("lookup", "lookup")))
                .withMessageContaining("lists a mcp tool more than once");
    }

    @Test
    void withoutSkillsThePromptIsTheSystemPromptAndMissingListsAreEmpty() {
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You judge.", null, null, null, null);

        assertThat(pack.composedSystemPrompt()).isEqualTo("You judge.");
        assertThat(pack.skills()).isEmpty();
        assertThat(pack.tools()).isEmpty();
        assertThat(pack.mcpTools()).isEmpty();
        assertThat(pack.reads()).isEmpty();
        assertThat(pack.writeMemories()).isEmpty();
        assertThat(pack.scope()).isNull();
        assertThat(pack.contract()).isEqualTo(AgentContract.defaults());
        assertThat(pack.episodes()).isNull();
        assertThat(pack.profile()).isEqualTo(CompiledProfile.empty());
        assertThat(pack.requiredChecks()).isEmpty();
        assertThat(pack.autoApprove()).isTrue();
    }

    @Test
    void aScopeIsTrimmedAndABlankOneRefused() {
        assertThat(scoped(" requirements\n").scope()).isEqualTo("requirements");
        assertThatIllegalArgumentException().isThrownBy(() -> scoped(" \n"))
                .withMessageContaining("has a blank scope");
    }

    private static AgentPack scoped(String scope) {
        return new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You judge.", List.of(), List.of(), List.of(),
                List.of(), null, null, null, scope);
    }

    @Test
    void skillsFollowThePromptUnderTheirTitles() {
        AgentPack pack = pack("You judge.", List.of(new Skill(new SkillId("tone"), "Tone", "Be brief.")), List.of());

        assertThat(pack.composedSystemPrompt()).isEqualTo("You judge.\n\n## Skill: Tone\nBe brief.");
    }

    @Test
    void theProfilesInstructionsForTheAgentFollowItsSkills() {
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("tone", RuleKind.DEFAULT, "Answer in English.", null, null),
                new ProfileRule("brief", RuleKind.PREFERENCE, "Answer briefly.", List.of(AgentId.TRACEABILITY), null)));
        AgentPack pack = profiled(List.of(new Skill(new SkillId("tone"), "Tone", "Be brief.")), null, profile);

        assertThat(pack.composedSystemPrompt())
                .isEqualTo("You judge.\n\n## Skill: Tone\nBe brief.\n\n## Profile\n- Default: Answer in English.");
    }

    @Test
    void theRequiredChecksAreTheContractsAndThenThoseTheProfileAddsEachOnce() {
        CompiledProfile profile = new CompiledProfile(List.of(new ProfileRule("guarded", RuleKind.HARD_CONSTRAINT,
                "Guarded.", List.of(AgentId.READINESS), List.of(HumanRules.CHECK, GUARD))));
        AgentPack pack = profiled(List.of(), new AgentContract(2, List.of(GUARD, ToolContract.CHECK)), profile);

        assertThat(pack.requiredChecks()).containsExactly(GUARD, ToolContract.CHECK, HumanRules.CHECK);
        assertThat(pack.composedSystemPrompt()).as("a hard constraint is enforced, not sent").isEqualTo("You judge.");
    }

    @Test
    void aCheckIsBoundByTheGuardOrByTheToolContractOrHumanRulesThePackHas() {
        AgentPack bare = profiled(List.of(), new AgentContract(1, EVERY_KIND_OF_CHECK), null);
        AgentPack equipped = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You judge.", List.of(),
                List.of(new ToolId("board")), List.of(), List.of(), null, null,
                new ToolContract(Map.of(new ToolId("board"), 1)), null, humanRules(),
                new AgentContract(1, EVERY_KIND_OF_CHECK), null, null);

        assertThat(bare.unboundChecks(OutputGuard.none())).containsExactlyElementsOf(EVERY_KIND_OF_CHECK);
        assertThat(bare.unboundChecks(guard())).containsExactly(ToolContract.CHECK, HumanRules.CHECK);
        assertThat(equipped.unboundChecks(OutputGuard.none())).containsExactly(GUARD);
        assertThat(equipped.unboundChecks(guard())).isEmpty();
    }

    private static AgentPack pack(String prompt, List<Skill> skills, List<ToolId> tools) {
        return new AgentPack(AgentId.READINESS, ModelRole.DECISION, prompt, skills, tools, List.of(), List.of());
    }

    private static AgentPack profiled(List<Skill> skills, AgentContract contract, CompiledProfile profile) {
        return new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You judge.", skills, List.of(), List.of(),
                List.of(), null, null, null, null, null, contract, null, profile);
    }

    private static HumanRules humanRules() {
        HumanPage page = new HumanPage("page", values -> "<p>page</p>", AskKind.REVIEW.outcomes(),
                "{\"type\":\"object\"}", "{}");
        return new HumanRules(List.of(new AskRule(1, new AskCondition.Always(), page, List.of())), List.of(),
                Duration.ofHours(1), 2);
    }

    private static OutputGuard<String> guard() {
        return new OutputGuard<>() {

            @Override
            public String verify(String output) {
                return output;
            }

            @Override
            public Set<CheckId> checks() {
                return Set.of(GUARD);
            }
        };
    }
}
