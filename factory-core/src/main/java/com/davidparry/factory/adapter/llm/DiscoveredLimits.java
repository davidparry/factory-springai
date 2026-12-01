package com.davidparry.factory.adapter.llm;

import java.util.Set;

/**
 * What a provider reports about one model, which the limits check compares with the model's
 * profile. A {@code null} limit is one the provider does not publish; capabilities are named as
 * the {@link ModelLimitsSource} reports them, such as Ollama's {@code tools} and {@code thinking}.
 * {@code id} is the model id the provider resolved the name to, and {@code digest} the build it
 * serves as {@code sha256:<hex>}; each is {@code null} where the provider reports none.
 */
public record DiscoveredLimits(Integer contextWindow, Integer maxOutputTokens, Set<String> capabilities, String id,
        String digest) {

    public DiscoveredLimits {
        capabilities = capabilities == null ? Set.of() : Set.copyOf(capabilities);
    }

    public DiscoveredLimits(Integer contextWindow, Integer maxOutputTokens, Set<String> capabilities) {
        this(contextWindow, maxOutputTokens, capabilities, null, null);
    }
}
