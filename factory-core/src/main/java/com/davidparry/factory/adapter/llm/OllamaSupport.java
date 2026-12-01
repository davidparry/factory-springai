package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;

import com.davidparry.factory.domain.model.ModelProfile;

/**
 * Models served by Ollama: {@code num_ctx}, {@code seed} and {@code think} on each request, tags
 * pinned to a build, the error Ollama answers for a prompt that does not fit, limits from
 * {@code /api/show}, and its done reasons. Ollama can drop the start of an overflowing prompt
 * without an error, so the prompt counts its replies report are checked.
 */
public final class OllamaSupport implements ProviderSupport {

    /** What Ollama answers when a request will not fit {@code num_ctx} and truncation is off. */
    static final String CONTEXT_FULL = "exceeds the available context size";

    private static final FinishReasons FINISH_REASONS = FinishReasons.normal("stop").truncated("length");

    private final OllamaChatModel model;

    private final OllamaApi api;

    /** Either is {@code null} when the starter configured none. */
    public OllamaSupport(OllamaChatModel model, OllamaApi api) {
        this.model = model;
        this.api = api;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.OLLAMA;
    }

    @Override
    public Optional<ChatModel> chatModel() {
        return Optional.ofNullable(this.model);
    }

    @Override
    public ChatOptions.Builder<?> options(ResolvedModel resolved) {
        OllamaChatOptions.Builder builder = OllamaChatOptions.builder()
                .model(resolved.model())
                .maxTokens(resolved.maxTokens());
        if (resolved.numCtx() != null) {
            builder.numCtx(resolved.numCtx());
        }
        if (resolved.seed() != null) {
            builder.seed(resolved.seed());
        }
        if (resolved.think() != null) {
            builder.thinkOption(resolved.think() ? ThinkOption.ThinkBoolean.ENABLED : ThinkOption.ThinkBoolean.DISABLED);
        }
        return builder;
    }

    @Override
    public Set<String> keys() {
        return Set.of("top-k", "seed", "think", "num-ctx");
    }

    /**
     * An Ollama tag is a pointer its registry can move to another build, so the model is named by an
     * explicit tag and its profile pins the build that tag has to serve.
     */
    @Override
    public void requireServable(ModelSettings.Merged merged, ModelProfile profile) {
        String model = profile.model();
        String tag = tag(model);
        if (tag == null || tag.equals("latest")) {
            throw new IllegalStateException(
                    "%s is '%s', and Ollama's latest moves whenever its registry publishes a build; name the most specific tag the registry publishes, such as qwen3:4b-thinking-2507-q4_K_M"
                            .formatted(merged.keyOf("model"), model));
        }
        if (profile.digest() == null) {
            throw new IllegalStateException(
                    "%s is '%s', whose profile pins no build; set its digest to the sha256 Ollama's /api/tags reports for it, in models/profiles.yml or factory.models.profiles.[%s]"
                            .formatted(merged.keyOf("model"), model, model));
        }
    }

    @Override
    public boolean contextFull(String body) {
        return body.contains(CONTEXT_FULL);
    }

    @Override
    public Optional<ModelLimitsSource> limitsSource() {
        return Optional.ofNullable(this.api).map(OllamaLimitsSource::new);
    }

    @Override
    public List<String> missingCapabilities(ResolvedModel model, Set<String> capabilities) {
        return capabilities.contains("tools") ? List.of()
                : List.of("lists no tools capability, so agents with tools will be refused");
    }

    @Override
    public boolean cutsLongPrompts() {
        return true;
    }

    /** Ollama reuses the start of the last prompt it evaluated for as long as the model stays loaded. */
    @Override
    public boolean cachesByItself() {
        return true;
    }

    @Override
    public FinishReasons finishReasons() {
        return FINISH_REASONS;
    }

    /** The tag after the colon in the last path segment of an Ollama name; {@code null} when there is none. */
    private static String tag(String model) {
        int colon = model.lastIndexOf(':');
        return colon > model.lastIndexOf('/') ? model.substring(colon + 1) : null;
    }
}
