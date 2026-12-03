package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;

import io.micrometer.observation.ObservationRegistry;

import com.embabel.agent.spi.LlmService;
import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.OptionsConverter;
import com.embabel.common.ai.model.PricingModel;

/**
 * Ollama models, each as an Embabel {@link SpringAiLlmService} over Spring AI's Ollama chat model.
 * Its options converter sends {@code truncate: false}, so a prompt over {@code num_ctx} fails the
 * step instead of losing its oldest messages, and the model's window, seed, thinking switch and
 * keep-alive.
 */
public final class OllamaModels implements ProviderModels {

    private final OllamaApi api;

    private final ObservationRegistry observations;

    private final String keepAlive;

    /** @param keepAlive how long Ollama keeps a model loaded after its last call, such as {@code 30m} */
    public OllamaModels(OllamaApi api, ObservationRegistry observations, String keepAlive) {
        this.api = Objects.requireNonNull(api, "api");
        this.observations = Objects.requireNonNull(observations, "observations");
        this.keepAlive = keepAlive == null || keepAlive.isBlank() ? null : keepAlive.strip();
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.OLLAMA;
    }

    @Override
    public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
        OllamaChatModel chat = OllamaChatModel.builder()
                .ollamaApi(this.api)
                .options(OllamaChatOptions.builder().model(settings.model()).build())
                .toolCallingManager(ToolCallingManager.builder().observationRegistry(this.observations).build())
                .observationRegistry(this.observations)
                .build();
        return new SpringAiLlmService(settings.model(), "ollama", chat, new Converter(settings, this.keepAlive), null, List.of(),
                pricing);
    }

    /** {@link LlmOptions} as Ollama's chat options, with the settings only a model has. */
    record Converter(ModelSettings settings, String keepAlive) implements OptionsConverter {

        @Override
        public ChatOptions convertOptions(LlmOptions options, String model) {
            OllamaChatOptions.Builder builder = OllamaChatOptions.builder()
                    .model(model)
                    .temperature(options.getTemperature())
                    .topP(options.getTopP())
                    .topK(options.getTopK())
                    .numPredict(options.getMaxTokens())
                    .numCtx(this.settings.numCtx())
                    .seed(this.settings.seed())
                    .keepAlive(this.keepAlive)
                    .truncate(false);
            if (this.settings.think() != null) {
                if (this.settings.think()) {
                    builder.enableThinking();
                }
                else {
                    builder.disableThinking();
                }
            }
            return builder.build();
        }
    }
}
