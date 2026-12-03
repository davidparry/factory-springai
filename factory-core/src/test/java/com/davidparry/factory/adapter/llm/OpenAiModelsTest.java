package com.davidparry.factory.adapter.llm;

import java.util.Map;

import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;

import com.embabel.agent.openai.OpenAiCompatibleModelFactory;
import com.embabel.agent.openai.OpenAiReasoningEffort;
import com.embabel.common.ai.model.LlmOptions;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiModelsTest {

    private final OpenAiModels models = new OpenAiModels(
            new OpenAiCompatibleModelFactory(null, "not-set", null, null, Map.of(), ObservationRegistry.NOOP));

    @Test
    void effortBecomesTheReasoningEffort() {
        ModelSettings settings = new ModelSettings(ModelProvider.OPENAI, "gpt-5.5", null, null, null, null, null,
                "medium", null, null, null, null, null);

        assertThat(OpenAiReasoningEffort.getOpenAiReasoningEffort(this.models.tune(new LlmOptions(), settings)))
                .isEqualTo("medium");
    }

    @Test
    void withoutEffortTheOptionsAreUnchanged() {
        LlmOptions options = new LlmOptions();

        assertThat(this.models.tune(options, ModelSettings.of(ModelProvider.OPENAI, "gpt-5.5"))).isSameAs(options);
        assertThat(this.models.provider()).isEqualTo(ModelProvider.OPENAI);
    }
}
