package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AgentSpecTest {

    @Test
    void composesSkillsIntoTheSystemPromptInOrder() {
        AgentSpec<String, String> spec = probe().skills(
                new Skill(new SkillId("first"), "First", "do this first"),
                new Skill(new SkillId("second"), "Second", "then this")).build();

        assertThat(spec.composedSystemPrompt()).isEqualTo(
                "You are a probe.\n\n## Skill: First\ndo this first\n\n## Skill: Second\nthen this");
    }

    /**
     * {@link AgentSpec#compose} takes the model role from the {@link AgentPack} and the user message
     * and guard from the {@link AgentBinding}; a pack without an {@code llm} block asks nothing of its
     * model.
     */
    @Test
    void composeJoinsAPackToAJavaBinding() {
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.", List.of(), List.of(),
                List.of(), List.of());
        AgentBinding<String, String> binding = AgentBinding.of(AgentId.READINESS, String.class, String.class, in -> in);
        AgentSpec<String, String> spec = AgentSpec.compose(pack, binding);
        assertThat(spec.modelRole()).isEqualTo(ModelRole.DECISION);
        assertThat(spec.userMessage().apply("x")).isEqualTo("x");
        assertThat(spec.guard().verify("ok")).isEqualTo("ok");
        assertThat(spec.llm()).as("a pack without an llm block asks nothing of its model").isEqualTo(LlmOptions.none());
    }

    /**
     * {@link AgentSpec#compose} carries the pack's {@link LlmOptions}, and options that set only blank
     * text are empty.
     */
    @Test
    void composeCarriesThePacksModelSettings() {
        LlmOptions llm = new LlmOptions("ollama", "qwen3:4b-thinking-2507-q4_K_M", null, null, null, 7, 1024, null, null,
                null, null, null);
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.", List.of(), List.of(),
                List.of(), List.of(), null, llm);

        AgentSpec<String, String> spec = AgentSpec.compose(pack,
                AgentBinding.of(AgentId.READINESS, String.class, String.class, in -> in));

        assertThat(spec.llm()).isEqualTo(llm);
        assertThat(new LlmOptions(" ", "", null, null, null, null, null, " ", null, null, null, " ").isEmpty()).isTrue();
    }

    @Test
    void aPackCannotBeBoundToAnotherAgent() {
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.", List.of(), List.of(),
                List.of(), List.of());

        assertThatIllegalArgumentException()
                .isThrownBy(() -> AgentSpec.compose(pack,
                        AgentBinding.of(AgentId.CLARIFICATION, String.class, String.class, in -> in)))
                .withMessage("Pack 'readiness' cannot be bound to 'clarification'");
    }

    @Test
    void aSpecThatListsNothingHasNoSkillsToolsReadsWritesToolContractOrProfile() {
        AgentSpec<String, String> spec = new AgentSpec<>(AgentId.READINESS, ModelRole.DECISION, "You are the judge.",
                null, null, null, null, String.class, String.class, in -> in, OutputGuard.none(), null, null, null,
                null, null, null);

        assertThat(spec.skills()).isEmpty();
        assertThat(spec.tools()).isEmpty();
        assertThat(spec.mcpTools()).isEmpty();
        assertThat(spec.reads()).isEmpty();
        assertThat(spec.writeMemories()).isEmpty();
        assertThat(spec.llm()).isEqualTo(LlmOptions.none());
        assertThat(spec.toolContract()).isEqualTo(ToolContract.none());
        assertThat(spec.contract()).isEqualTo(AgentContract.defaults());
        assertThat(spec.episodes()).isNull();
        assertThat(spec.profile()).isEqualTo(CompiledProfile.empty());
        assertThat(probe().build().profile()).isEqualTo(CompiledProfile.empty());
        assertThat(probe().build().contract()).isEqualTo(AgentContract.defaults());
    }

    /**
     * {@link AgentSpec#compose} carries the pack's contract, episodes and profile, so the spec's
     * prompt is the pack's, word for word.
     */
    @Test
    void composeCarriesThePacksContractEpisodesAndProfileSoBothPromptsAreTheSame() {
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion.", null, null)));
        AgentContract contract = new AgentContract(2, List.of(new CheckId("readiness-guard")));
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.",
                List.of(new Skill(new SkillId("tone"), "Tone", "Be brief.")), List.of(), List.of(), List.of(), null,
                null, null, null, null, contract, new EpisodesReference(2), profile);

        AgentSpec<String, String> spec = AgentSpec.compose(pack,
                AgentBinding.of(AgentId.READINESS, String.class, String.class, in -> in));

        assertThat(spec.contract()).isEqualTo(contract);
        assertThat(spec.episodes()).isEqualTo(new EpisodesReference(2));
        assertThat(spec.profile()).isEqualTo(profile);
        assertThat(spec.composedSystemPrompt()).isEqualTo(pack.composedSystemPrompt()).isEqualTo(
                "You are the judge.\n\n## Skill: Tone\nBe brief.\n\n## Profile\n- Required: Cite every criterion.");
    }

    @Test
    void theBuilderCarriesTheContractAndEpisodesItIsGiven() {
        AgentContract contract = new AgentContract(3, null);

        AgentSpec<String, String> spec = probe().contract(contract).episodes(new EpisodesReference(1)).build();

        assertThat(spec.contract()).isEqualTo(contract);
        assertThat(spec.episodes()).isEqualTo(new EpisodesReference(1));
    }

    @Test
    void theBuilderCarriesTheModelSettingsItIsGiven() {
        LlmOptions llm = new LlmOptions("ollama", "qwen3:8b-q4_K_M", null, null, null, null, 2048, null, null, null,
                null, null);

        assertThat(probe().llm(llm).build().llm()).isEqualTo(llm);
    }

    @Test
    void composeAndTheBuilderCarryThePacksMcpTools() {
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.", List.of(), List.of(),
                List.of(), List.of(), null, null, null, null, null, null, null, null, List.of("lookup"));

        AgentSpec<String, String> spec = AgentSpec.compose(pack,
                AgentBinding.of(AgentId.READINESS, String.class, String.class, in -> in));

        assertThat(spec.mcpTools()).containsExactly("lookup");
        assertThat(probe().mcpTools("lookup").build().mcpTools()).containsExactly("lookup");
        assertThatIllegalArgumentException().isThrownBy(() -> probe().mcpTools("lookup", "lookup").build())
                .withMessageContaining("mcp tool");
    }

    @Test
    void latestReadsComeBeforeAllReadsAndASliceIsReadOnlyOnce() {
        AgentSpec<String, String> spec = probe().readAllMemories(MemoryId.PRIOR_QA)
                .readMemories(MemoryId.REQUIREMENTS)
                .build();

        assertThat(spec.reads()).containsExactly(MemoryRead.latest(MemoryId.REQUIREMENTS),
                MemoryRead.all(MemoryId.PRIOR_QA));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> probe().readMemories(MemoryId.PRIOR_QA).readAllMemories(MemoryId.PRIOR_QA).build())
                .withMessageContaining("read memory");
    }

    @Test
    void aSpecWithoutSkillsIsJustTheSystemPrompt() {
        assertThat(probe().build().composedSystemPrompt()).isEqualTo("You are a probe.");
    }

    @Test
    void rejectsABlankPromptDuplicateToolsAndDuplicateSkills() {
        assertThatIllegalArgumentException().isThrownBy(() -> probe().systemPrompt(" ").build())
                .withMessageContaining("system prompt");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> probe().tools(new ToolId("lookup"), new ToolId("lookup")).build())
                .withMessageContaining("tool");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> probe().skills(new Skill(new SkillId("a"), "A", "one"),
                        new Skill(new SkillId("a"), "A2", "two")).build())
                .withMessageContaining("skill");
    }

    /**
     * An {@link AgentId} is trimmed and equals the constant it spells; {@link AgentId},
     * {@link SkillId} and {@link ToolId} refuse a blank value, and a {@link Skill} refuses a blank
     * title or body.
     */
    @Test
    void agentIdsAreTrimmedValueObjects() {
        assertThat(new AgentId(" readiness ")).isEqualTo(AgentId.READINESS);
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentId(" ")).withMessageContaining("id");
        assertThatIllegalArgumentException().isThrownBy(() -> new SkillId(" ")).withMessageContaining("id");
        assertThatIllegalArgumentException().isThrownBy(() -> new ToolId(" ")).withMessageContaining("id");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Skill(new SkillId("x"), " ", "body"))
                .withMessageContaining("title");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Skill(new SkillId("x"), "Title", " "))
                .withMessageContaining("body");
    }

    private static AgentSpec.Builder<String, String> probe() {
        return AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input);
    }
}
