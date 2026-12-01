package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.agent.ContextSettings;

/**
 * {@code factory.context}: the room every agent budget sets aside besides its prompt and reply, and
 * when an Ollama call that read far fewer prompt tokens than estimated counts as truncated. Unset
 * values take the {@link ContextSettings#defaults() defaults}.
 */
@ConfigurationProperties("factory.context")
public record ContextProperties(Integer toolResultMaxTokens, Integer reservedToolCalls, Integer safetyMarginTokens,
        Double truncationRatio, Integer truncationMinTokens) {

    public ContextSettings toSettings() {
        ContextSettings defaults = ContextSettings.defaults();
        return new ContextSettings(
                this.toolResultMaxTokens != null ? this.toolResultMaxTokens : defaults.toolResultMaxTokens(),
                this.reservedToolCalls != null ? this.reservedToolCalls : defaults.reservedToolCalls(),
                this.safetyMarginTokens != null ? this.safetyMarginTokens : defaults.safetyMarginTokens(),
                this.truncationRatio != null ? this.truncationRatio : defaults.truncationRatio(),
                this.truncationMinTokens != null ? this.truncationMinTokens : defaults.truncationMinTokens());
    }
}
