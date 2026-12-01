package com.davidparry.factory.adapter.llm;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.ai.ollama.api.OllamaApi;

/**
 * Reads {@code <architecture>.context_length} and the capability list from Ollama's
 * {@code /api/show}, and the pulled build's digest from {@code /api/tags}. Ollama publishes no
 * output limit. {@link OllamaSupport} offers it to the limits check as Ollama's
 * {@link ModelLimitsSource}.
 */
public final class OllamaLimitsSource implements ModelLimitsSource {

    private static final String CONTEXT_LENGTH_SUFFIX = ".context_length";

    private final OllamaApi api;

    public OllamaLimitsSource(OllamaApi api) {
        this.api = api;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.OLLAMA;
    }

    @Override
    public Optional<DiscoveredLimits> discover(String model) {
        OllamaApi.ShowModelResponse shown = this.api.showModel(new OllamaApi.ShowModelRequest(model));
        Set<String> capabilities = shown.capabilities() == null ? Set.of() : Set.copyOf(shown.capabilities());
        return Optional.of(new DiscoveredLimits(contextLength(shown.modelInfo()), null, capabilities, null,
                digest(model)));
    }

    /** The digest of the build pulled under {@code model}, or {@code null} when the list leaves it out. */
    private String digest(String model) {
        OllamaApi.ListModelResponse pulled = this.api.listModels();
        if (pulled == null || pulled.models() == null) {
            return null;
        }
        return pulled.models().stream()
                .filter(listed -> model.equals(listed.name()) || model.equals(listed.model()))
                .map(OllamaApi.Model::digest)
                .filter(digest -> digest != null && !digest.isBlank())
                .map(digest -> digest.startsWith("sha256:") ? digest : "sha256:" + digest)
                .findFirst()
                .orElse(null);
    }

    static Integer contextLength(Map<String, Object> modelInfo) {
        if (modelInfo == null) {
            return null;
        }
        return modelInfo.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(CONTEXT_LENGTH_SUFFIX))
                .map(Map.Entry::getValue)
                .filter(Number.class::isInstance)
                .map(value -> ((Number) value).intValue())
                .findFirst()
                .orElse(null);
    }
}
