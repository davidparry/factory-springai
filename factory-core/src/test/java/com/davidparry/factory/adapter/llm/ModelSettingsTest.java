package com.davidparry.factory.adapter.llm;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ModelSettingsTest {

    private static final ModelSettings ROLE = new ModelSettings(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", 0.2, 0.9,
            40, 7, 4096, "high", null, true, PromptCache.SYSTEM, "1h", 120_000);

    @Test
    void aHigherLayerWinsKeyByKey() {
        ModelSettings agent = new ModelSettings(null, null, 0.0, null, null, null, 8192, null, null, null, null, null,
                null);

        ModelSettings merged = agent.over(ROLE);

        assertThat(merged).isEqualTo(new ModelSettings(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", 0.0, 0.9, 40, 7,
                8192, "high", null, true, PromptCache.SYSTEM, "1h", 120_000));
    }

    @Test
    void anotherModelKeepsTheSamplingKeysAndDropsTheModelKeysBelowIt() {
        ModelSettings merged = ModelSettings.of(null, "claude-haiku-5").over(ROLE);

        assertThat(merged.model()).isEqualTo("claude-haiku-5");
        assertThat(merged.temperature()).isEqualTo(0.2);
        assertThat(merged.seed()).isEqualTo(7);
        assertThat(merged.maxTokens()).isNull();
        assertThat(merged.effort()).isNull();
        assertThat(merged.think()).isNull();
        assertThat(merged.promptCache()).isNull();
        assertThat(merged.maxPromptTokens()).isNull();
    }

    @Test
    void restatingTheModelKeepsEveryKey() {
        assertThat(ModelSettings.of(ModelProvider.ANTHROPIC, "claude-sonnet-5-5").over(ROLE)).isEqualTo(ROLE);
    }

    @Test
    void aProviderSwitchMustNameItsModel() {
        assertThatIllegalStateException().isThrownBy(() -> ModelSettings.of(ModelProvider.OLLAMA, null).over(ROLE))
                .withMessage("Switching the provider to ollama needs a model too");
        assertThat(ModelSettings.of(ModelProvider.OLLAMA, "qwen3:8b").over(ROLE).provider())
                .isEqualTo(ModelProvider.OLLAMA);
    }

    @Test
    void aFallbackRunsTheAgentsSamplingOnItsOwnModelKeys() {
        ModelSettings agent = new ModelSettings(null, null, 0.7, null, 50, null, 9000, null, null, null, null, null,
                null);
        ModelSettings fallback = new ModelSettings(ModelProvider.OLLAMA, "qwen3:8b", 0.1, 0.5, null, 3, 2048, null,
                16384, false, null, null, null);

        ModelSettings sampled = fallback.sampledAs(agent);

        assertThat(sampled).isEqualTo(new ModelSettings(ModelProvider.OLLAMA, "qwen3:8b", 0.7, 0.5, 50, 3, 2048, null,
                16384, false, null, null, null));
    }

    @Test
    void samplingIsAnyOfTemperatureTopPTopKOrSeed() {
        assertThat(ModelSettings.of(ModelProvider.OLLAMA, "qwen3:8b").samples()).isFalse();
        assertThat(ROLE.samples()).isTrue();
        assertThat(new ModelSettings(null, null, null, null, null, 1, null, null, null, null, null, null, null)
                .samples()).isTrue();
        assertThat(new ModelSettings(null, null, null, null, 5, null, null, null, null, null, null, null, null)
                .samples()).isTrue();
        assertThat(new ModelSettings(null, null, null, 0.5, null, null, null, null, null, null, null, null, null)
                .samples()).isTrue();
    }

    @Test
    void aRoleNeedsAProviderAndAModel() {
        assertThat(ROLE.requireComplete("factory.models.design")).isSameAs(ROLE);
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.of(ModelProvider.OLLAMA, " ").requireComplete("factory.models.design"))
                .withMessage("factory.models.design needs both a provider and a model");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelSettings.of(null, "qwen3:8b").requireComplete("factory.models.decision"));
    }

    @Test
    void blankTextMeansUnsetAndEffortIsLowMediumOrHigh() {
        ModelSettings blank = new ModelSettings(ModelProvider.OLLAMA, " ", null, null, null, null, null, " ", null,
                null, null, " ", null);

        assertThat(blank.model()).isNull();
        assertThat(blank.effort()).isNull();
        assertThat(blank.promptCacheTtl()).isNull();
        assertThat(new ModelSettings(null, " m ", null, null, null, null, null, " MEDIUM ", null, null, null, " 5m ",
                null)).extracting(ModelSettings::model, ModelSettings::effort, ModelSettings::promptCacheTtl)
                .containsExactly("m", "medium", "5m");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ModelSettings(null, null, null, null, null, null, null, "max", null, null, null,
                        null, null))
                .withMessage("A model's effort is low, medium or high, not max");
    }
}
