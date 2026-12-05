package com.davidparry.factory.adapter.llm;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.PromptCache;
import com.davidparry.factory.testsupport.Models;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ModelSettingsTest {

    private static final ModelSettings.Layer CLAUDE = ModelSettings.Layer.category(ModelRole.DESIGN,
            Models.anthropic("claude-sonnet-5-5").temperature(0.2).topP(0.9).seed(3).maxTokens(16000).effort("medium")
                    .promptCache(PromptCache.CONVERSATION).promptCacheTtl("1h").settings());

    private static final ModelSettings.Layer JUDGE = ModelSettings.Layer.category(ModelRole.DECISION,
            Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).settings());

    @Test
    void aHigherLayerWinsKeyByKeyAndEachKeyNamesWhereItWasSet() {
        ModelSettings.Merged merged = ModelSettings.merge(ModelRole.DESIGN, List.of(CLAUDE,
                pack(AgentId.DESIGN_COMPONENTS, Models.keys().maxTokens(12000)),
                environment(AgentId.DESIGN_COMPONENTS, Models.keys().effort("high"))));

        assertThat(merged.settings().maxTokens()).isEqualTo(12000);
        assertThat(merged.settings().effort()).isEqualTo("high");
        assertThat(merged.settings().temperature()).isEqualTo(0.2);
        assertThat(merged.keyOf("max-tokens")).isEqualTo("llm.max-tokens in agent pack 'design.components'");
        assertThat(merged.keyOf("effort")).isEqualTo("factory.models.agents.[design.components].effort");
        assertThat(merged.keyOf("temperature")).isEqualTo("factory.models.design.temperature");
        assertThat(merged.keyOf("top-k")).as("unset keys point where the category would set them")
                .isEqualTo("factory.models.design.top-k");
    }

    @Test
    void anotherModelKeepsTheSamplingKeysAndDropsTheModelKeysBelowIt() {
        ModelSettings.Merged local = ModelSettings.merge(ModelRole.DESIGN,
                List.of(CLAUDE,
                        environment(AgentId.DESIGN_COMPONENTS, Models.ollama("qwen3:4b-thinking-2507-q4_K_M"))));

        assertThat(local.settings().provider()).isEqualTo(ModelProvider.OLLAMA);
        assertThat(local.settings().temperature()).isEqualTo(0.2);
        assertThat(local.settings().topP()).isEqualTo(0.9);
        assertThat(local.settings().seed()).isEqualTo(3);
        assertThat(local.settings().maxTokens()).as("Claude's output limit").isNull();
        assertThat(local.settings().effort()).as("Claude's effort never lands on Ollama").isNull();
        assertThat(local.keyOf("max-tokens")).isEqualTo("factory.models.design.max-tokens");
    }

    @Test
    void aModelChangeOnTheSameProviderResetsModelKeysButRestatingTheModelDoesNot() {
        ModelSettings.Merged haiku = ModelSettings.merge(ModelRole.DESIGN,
                List.of(CLAUDE, pack(AgentId.READINESS, Models.keys().model("claude-haiku-5"))));
        ModelSettings.Merged same = ModelSettings.merge(ModelRole.DESIGN,
                List.of(CLAUDE, pack(AgentId.READINESS, Models.anthropic("claude-sonnet-5-5"))));

        assertThat(haiku.settings().provider()).isEqualTo(ModelProvider.ANTHROPIC);
        assertThat(haiku.settings().maxTokens()).isNull();
        assertThat(haiku.settings().effort()).isNull();
        assertThat(haiku.settings().promptCache()).as("the cache keys belong to the model they were set for")
                .isNull();
        assertThat(haiku.settings().promptCacheTtl()).isNull();
        assertThat(same.settings().maxTokens()).isEqualTo(16000);
        assertThat(same.settings().effort()).isEqualTo("medium");
        assertThat(same.settings().promptCache()).isEqualTo(PromptCache.CONVERSATION);
        assertThat(same.settings().promptCacheTtl()).isEqualTo("1h");
    }

    @Test
    void aProviderSwitchMustNameItsModel() {
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DESIGN, List.of(CLAUDE,
                        environment(AgentId.DESIGN_COMPONENTS, Models.keys().provider(ModelProvider.OLLAMA)))))
                .withMessageContaining("factory.models.agents.[design.components].provider switches the provider to ollama")
                .withMessageContaining("set factory.models.agents.[design.components].model too");
    }

    @Test
    void aCategoryNeedsAProviderAndAModel() {
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DESIGN,
                        List.of(ModelSettings.Layer.category(ModelRole.DESIGN, Models.keys().maxTokens(10).settings()))))
                .withMessageContaining("factory.models.design needs both a provider and a model");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DESIGN, List.of(ModelSettings.Layer.category(
                        ModelRole.DESIGN, Models.keys().provider(ModelProvider.OLLAMA).settings()))))
                .as("a provider alone").withMessageContaining("factory.models.design needs both a provider and a model");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DESIGN, List.of(ModelSettings.Layer.category(
                        ModelRole.DESIGN, Models.keys().model("qwen3:4b-thinking-2507-q4_K_M").settings()))))
                .as("a model alone").withMessageContaining("factory.models.design needs both a provider and a model");
        assertThatIllegalArgumentException().isThrownBy(() -> ModelSettings.merge(ModelRole.DESIGN, List.of()))
                .withMessage("Model settings need at least one layer");
    }

    @Test
    void aLayerWithoutSettingsSetsNothing() {
        ModelSettings.Layer empty = ModelSettings.Layer.yaml("factory.models.design.fallbacks[2]", null);

        assertThat(empty.settings().values()).isEmpty();
        assertThat(empty.settings().get("model")).isNull();
    }

    @Test
    void decisionAgentsMaySetNoSamplingKeyAtAnyLayer() {
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DECISION, List.of(ModelSettings.Layer.category(
                        ModelRole.DECISION,
                        Models.ollama("qwen3:4b-thinking-2507-q4_K_M").temperature(0.4).settings()))))
                .withMessageContaining("factory.models.decision.temperature is set")
                .withMessageContaining("temperature 0");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DECISION,
                        List.of(JUDGE, pack(AgentId.READINESS, Models.keys().topP(0.5)))))
                .withMessageContaining("llm.top-p in agent pack 'readiness' is set");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.merge(ModelRole.DECISION,
                        List.of(JUDGE, environment(AgentId.READINESS, Models.keys().topK(5)))))
                .withMessageContaining("factory.models.agents.[readiness].top-k is set");

        ModelSettings.Merged seeded = ModelSettings.merge(ModelRole.DECISION,
                List.of(JUDGE, environment(AgentId.READINESS, Models.keys().seed(42))));
        assertThat(seeded.settings().seed()).as("a seed makes a verdict more reproducible, not less").isEqualTo(42);
    }

    @Test
    void aPackNamesItsProviderAsTextAndAnEmptyBlockAddsNoLayer() {
        LlmOptions gemini = new LlmOptions("gemini", "gemini-3", null, null, null, null, null, null, null, null, null,
                null);
        LlmOptions ollama = new LlmOptions("Ollama", "qwen3:4b-thinking-2507-q4_K_M", null, null, null, null, null, null,
                null, null, null, null);

        assertThatIllegalStateException().isThrownBy(() -> ModelSettings.fromPack(AgentId.DESIGN_COMPONENTS, gemini))
                .withMessageContaining("llm.provider in agent pack 'design.components' is 'gemini'")
                .withMessageContaining("anthropic, modeljars, ollama or openai");
        assertThat(ModelSettings.fromPack(AgentId.DESIGN_COMPONENTS, ollama).provider()).isEqualTo(ModelProvider.OLLAMA);
        assertThat(ModelSettings.fromPack(AgentId.DESIGN_COMPONENTS, LlmOptions.none())).isNull();
        assertThat(ModelSettings.fromPack(AgentId.DESIGN_COMPONENTS, null)).isNull();
    }

    @Test
    void aFallbackRunsTheAgentsSamplingOnItsOwnModelKeys() {
        ModelSettings.Merged own = ModelSettings.merge(ModelRole.DESIGN,
                List.of(CLAUDE, environment(AgentId.DESIGN_COMPONENTS, Models.keys().temperature(0.3))));
        ModelSettings.Layer fallback = ModelSettings.Layer.yaml("factory.models.design.fallbacks[0]",
                Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").maxTokens(4096).settings());

        ModelSettings.Merged onFallback = own.fallbackTo(fallback);

        assertThat(onFallback.settings().model()).isEqualTo("qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        assertThat(onFallback.settings().temperature()).isEqualTo(0.3);
        assertThat(onFallback.settings().maxTokens()).isEqualTo(4096);
        assertThat(onFallback.settings().effort()).isNull();
        assertThat(onFallback.keyOf("max-tokens")).isEqualTo("factory.models.design.fallbacks[0].max-tokens");
        assertThat(onFallback.keyOf("temperature")).isEqualTo("factory.models.agents.[design.components].temperature");
    }

    @Test
    void theCategoryDefaultAsAFallbackBringsItsModelKeysButNotItsSampling() {
        ModelSettings.Merged own = ModelSettings.merge(ModelRole.DESIGN,
                List.of(CLAUDE, environment(AgentId.DESIGN_COMPONENTS,
                        Models.ollama("qwen3:4b-thinking-2507-q4_K_M").temperature(0.5))));

        ModelSettings.Merged back = own.fallbackTo(CLAUDE.withoutSampling());

        assertThat(back.settings().model()).isEqualTo("claude-sonnet-5-5");
        assertThat(back.settings().maxTokens()).isEqualTo(16000);
        assertThat(back.settings().effort()).isEqualTo("medium");
        assertThat(back.settings().temperature()).as("the agent's own").isEqualTo(0.5);
        assertThat(back.settings().topP()).as("still the category's, through the agent").isEqualTo(0.9);
    }

    @Test
    void aFallbackSetsNoSamplingAndNamesItsModel() {
        ModelSettings.Merged own = ModelSettings.merge(ModelRole.DESIGN, List.of(CLAUDE));

        assertThatIllegalStateException()
                .isThrownBy(() -> own.fallbackTo(ModelSettings.Layer.yaml("factory.models.design.fallbacks[1]",
                        Models.ollama("qwen3:4b-thinking-2507-q4_K_M").temperature(0.9).settings())))
                .withMessageContaining("factory.models.design.fallbacks[1].temperature is set")
                .withMessageContaining("agent's own sampling keys");
        assertThatIllegalStateException()
                .isThrownBy(() -> own.fallbackTo(ModelSettings.Layer.yaml("factory.models.design.fallbacks[0]",
                        Models.keys().maxTokens(100).settings())))
                .withMessageContaining("factory.models.design.fallbacks[0] needs both a provider and a model");
        assertThatIllegalStateException()
                .isThrownBy(() -> own.fallbackTo(ModelSettings.Layer.yaml("factory.models.design.fallbacks[2]",
                        Models.keys().provider(ModelProvider.OLLAMA).settings())))
                .withMessageContaining("factory.models.design.fallbacks[2] needs both a provider and a model");
    }

    @Test
    void blankTextMeansUnset() {
        ModelSettings blank = new ModelSettings(ModelProvider.OLLAMA, " ", null, null, null, null, null, " ", null,
                null, null, " ");

        assertThat(blank.model()).isNull();
        assertThat(blank.effort()).isNull();
        assertThat(blank.promptCacheTtl()).isNull();
        assertThat(ModelSettings.of(ModelProvider.OLLAMA, " qwen3:4b-thinking-2507-q4_K_M ").model())
                .isEqualTo("qwen3:4b-thinking-2507-q4_K_M");
    }

    private static ModelSettings.Layer pack(AgentId agent, Models settings) {
        return ModelSettings.Layer.pack(agent, settings.settings());
    }

    private static ModelSettings.Layer environment(AgentId agent, Models settings) {
        return ModelSettings.Layer.yaml("factory.models.agents.[%s]".formatted(agent.value()), settings.settings());
    }
}
