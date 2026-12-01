package com.davidparry.factory.adapter.llm;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.models.ModelCapabilities;
import com.anthropic.models.models.ModelInfo;

/**
 * Reads {@code max_input_tokens}, {@code max_tokens}, capabilities and the resolved {@code id} from
 * Anthropic's Models API, which answers an alias with the snapshot it points at.
 */
public final class AnthropicLimitsSource implements ModelLimitsSource {

    private final AnthropicClient client;

    public AnthropicLimitsSource(AnthropicClient client) {
        this.client = client;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.ANTHROPIC;
    }

    @Override
    public Optional<DiscoveredLimits> discover(String model) {
        ModelInfo info = this.client.models().retrieve(model);
        Set<String> capabilities = new TreeSet<>();
        info.capabilities().ifPresent(reported -> collect(reported, capabilities));
        return Optional.of(new DiscoveredLimits(info.maxInputTokens().map(AnthropicLimitsSource::tokens).orElse(null),
                info.maxTokens().map(AnthropicLimitsSource::tokens).orElse(null), capabilities, info.id(), null));
    }

    private static void collect(ModelCapabilities reported, Set<String> capabilities) {
        addIf(capabilities, "thinking", () -> reported.thinking().supported());
        addIf(capabilities, "structured-outputs", () -> reported.structuredOutputs().supported());
        addIf(capabilities, "effort", () -> reported.effort().supported());
    }

    /** A capability the response leaves out is treated as unknown rather than failing the check. */
    private static void addIf(Set<String> capabilities, String name, BooleanSupplier supported) {
        try {
            if (supported.getAsBoolean()) {
                capabilities.add(name);
            }
        }
        catch (RuntimeException ex) {
            // absent from this response
        }
    }

    private static Integer tokens(Long value) {
        return (int) Math.min(Integer.MAX_VALUE, value);
    }
}
