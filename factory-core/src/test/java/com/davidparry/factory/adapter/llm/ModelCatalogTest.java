package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ModelCatalogTest {

    private static final ModelSettings DESIGN = new ModelSettings(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", 0.2,
            null, null, null, 8000, null, null, null, null, null, null);

    private static final ModelSettings FALLBACK = ModelSettings.of(ModelProvider.OLLAMA, "qwen3.6:35b");

    private static final ModelSettings JUDGE = ModelSettings.of(ModelProvider.OLLAMA, "qwen3:8b");

    private static final ModelSettings OWN = new ModelSettings(ModelProvider.OPENAI, "gpt-5.5", 0.7, null, null, null,
            null, null, null, null, null, null, null);

    private final ModelCatalog catalog = new ModelCatalog(
            Map.of(ModelRole.DESIGN, new ModelCatalog.Role(DESIGN, List.of(FALLBACK)), ModelRole.DECISION,
                    new ModelCatalog.Role(JUDGE, null)),
            Map.of("design.components", OWN));

    @Test
    void anAgentWithItsOwnModelTriesItThenItsRolesModelThenTheFallbacksOnItsSampling() {
        List<ModelSettings> candidates = this.catalog.candidates("design.components", ModelRole.DESIGN);

        assertThat(candidates).extracting(ModelSettings::model).containsExactly("gpt-5.5", "claude-sonnet-5-5",
                "qwen3.6:35b");
        assertThat(candidates).extracting(ModelSettings::temperature).containsOnly(0.7);
    }

    @Test
    void anAgentWithoutOneTriesItsRolesModelThenTheFallbacks() {
        assertThat(this.catalog.candidates("design.risks", ModelRole.DESIGN)).extracting(ModelSettings::model)
                .containsExactly("claude-sonnet-5-5", "qwen3.6:35b");
    }

    @Test
    void everyModelIncludesEachAgentsOwnOverEveryRole() {
        assertThat(this.catalog.all()).extracting(ModelSettings::model).containsExactlyInAnyOrder("claude-sonnet-5-5",
                "qwen3.6:35b", "qwen3:8b", "gpt-5.5", "gpt-5.5");
    }

    @Test
    void aRoleWithoutFallbacksHasNone() {
        assertThat(this.catalog.role(ModelRole.DECISION).fallbacks()).isEmpty();
        assertThat(this.catalog.overriddenAgents()).containsExactly("design.components");
    }

    @Test
    void aFallbackThatSetsASamplingKeyIsRefused() {
        assertThatIllegalStateException().isThrownBy(() -> new ModelCatalog.Role(DESIGN, List.of(OWN)))
                .withMessage("A fallback runs with its agent's sampling keys, so gpt-5.5 may set only model keys");
    }

    @Test
    void everyRoleNeedsAModel() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new ModelCatalog(Map.of(ModelRole.DESIGN, new ModelCatalog.Role(DESIGN, null)),
                        Map.of()))
                .withMessage("No model configured for role DECISION; set factory.models.decision");
    }
}
