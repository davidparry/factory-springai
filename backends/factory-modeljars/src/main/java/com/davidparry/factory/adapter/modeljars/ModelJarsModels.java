package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.modeljars.ModelJarDescriptor;
import org.springframework.ai.chat.prompt.ChatOptions;

import com.embabel.agent.spi.LlmService;
import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.OptionsConverter;
import com.embabel.common.ai.model.PricingModel;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.ProviderModels;

/**
 * Models run inside this JVM by ModelJars, each an Embabel {@link SpringAiLlmService} over the one
 * {@link ModelJarsChatModel}, and named by the Maven coordinate of its marker JAR: {@code num-ctx}
 * sizes the window and KV cache a model opens with, {@code seed} starts its sampler and
 * {@code think} picks the chat template with or without the thinking block. A marker pins its
 * weights by SHA-256, which ModelJars checks before it loads them. The weights download from
 * Hugging Face into {@code ~/.modeljars/cache} on a model's first call, and inference runs on the
 * CPU through the JDK's Vector API and native kernels, so the JVM needs both
 * {@link ModelJarsFailures#JVM_FLAGS}. A prompt that overflows the window fails rather than losing
 * its start.
 */
public final class ModelJarsModels implements ProviderModels, AutoCloseable {

    private final ModelJarsChatModel model;

    private final ModelJarsCatalog catalog;

    private final Supplier<List<String>> missingJvmFlags;

    /** {@code missingJvmFlags} names the {@link ModelJarsFailures#JVM_FLAGS} this JVM started without. */
    ModelJarsModels(ModelJarsChatModel model, ModelJarsCatalog catalog, Supplier<List<String>> missingJvmFlags) {
        this.model = Objects.requireNonNull(model, "model");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.missingJvmFlags = Objects.requireNonNull(missingJvmFlags, "missingJvmFlags");
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.MODELJARS;
    }

    /**
     * A model is named by its marker's full coordinate, never an alias or another version. The
     * window has to be set, because it sizes the KV cache the model opens with. Setting
     * {@code think} is refused unless each template the model was qualified with can switch, and
     * every model is refused in a JVM started without {@link ModelJarsFailures#JVM_FLAGS}.
     */
    @Override
    public void check(ModelSettings settings, String where) {
        String model = settings.model();
        ModelJarDescriptor marker = this.catalog.marker(model)
            .orElseThrow(() -> new IllegalStateException(
                    "%s names no ModelJars marker on the classpath; name a packaged marker by its full Maven coordinate, group:artifact:version"
                        .formatted(where)));
        if (settings.numCtx() == null) {
            throw new IllegalStateException(
                    "%s sets no num-ctx; set the window modeljars opens it with, which sizes its KV cache"
                        .formatted(where));
        }
        if (settings.think() != null && !this.catalog.switchesThinking(marker)) {
            throw new IllegalStateException(
                    "%s sets think to %s, but it has no chat template both with and without its thinking block; leave it unset"
                        .formatted(where, settings.think()));
        }
        List<String> missing = this.missingJvmFlags.get();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "%s is on modeljars, which runs it inside this JVM, but the JVM started without %s; start java with %s, or set JDK_JAVA_OPTIONS to them"
                        .formatted(where, String.join(" and ", missing),
                                String.join(" ", ModelJarsFailures.JVM_FLAGS)));
        }
    }

    @Override
    public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
        return new SpringAiLlmService(settings.model(), "modeljars", this.model, new Converter(settings), null,
                List.of(), pricing);
    }

    /** Closes the models that are open, at shutdown. */
    @Override
    public void close() {
        this.model.close();
    }

    /** {@link LlmOptions} as ModelJars' chat options, with the window, seed and thinking switch only a model has. */
    record Converter(ModelSettings settings) implements OptionsConverter {

        @Override
        public ChatOptions convertOptions(LlmOptions options, String model) {
            return ModelJarsChatOptions.builder()
                .model(model)
                .temperature(options.getTemperature())
                .topK(options.getTopK())
                .maxTokens(options.getMaxTokens())
                .numCtx(this.settings.numCtx())
                .seed(this.settings.seed())
                .think(this.settings.think())
                .build();
        }
    }
}
