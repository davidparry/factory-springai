package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AgentPackTest {

    @Test
    void aPackNeedsASystemPromptAndListsEachToolOnce() {
        assertThatIllegalArgumentException().isThrownBy(() -> pack(" ", List.of(), List.of()))
                .withMessageContaining("needs a system prompt");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> pack("You judge.", List.of(), List.of(new ToolId("board"), new ToolId("board"))))
                .withMessageContaining("lists a tool more than once");
    }

    @Test
    void withoutSkillsThePromptIsTheSystemPromptAndMissingListsAreEmpty() {
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You judge.", null, null, null, null);

        assertThat(pack.composedSystemPrompt()).isEqualTo("You judge.");
        assertThat(pack.skills()).isEmpty();
        assertThat(pack.tools()).isEmpty();
        assertThat(pack.reads()).isEmpty();
        assertThat(pack.writeMemories()).isEmpty();
        assertThat(pack.scope()).isNull();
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

    private static AgentPack pack(String prompt, List<Skill> skills, List<ToolId> tools) {
        return new AgentPack(AgentId.READINESS, ModelRole.DECISION, prompt, skills, tools, List.of(), List.of());
    }
}
