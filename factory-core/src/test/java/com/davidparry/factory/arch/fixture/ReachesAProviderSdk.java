package com.davidparry.factory.arch.fixture;

import org.springframework.ai.ollama.api.OllamaApi;

/** A shared class that talks to one provider's SDK instead of going through its ProviderSupport. */
public final class ReachesAProviderSdk {

    public String describe(OllamaApi api) {
        return String.valueOf(api);
    }
}
