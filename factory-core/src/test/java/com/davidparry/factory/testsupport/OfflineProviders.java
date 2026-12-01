package com.davidparry.factory.testsupport;

import java.util.List;

import com.davidparry.factory.adapter.llm.AnthropicSupport;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.OllamaSupport;
import com.davidparry.factory.adapter.llm.OpenAiSupport;
import com.davidparry.factory.adapter.llm.ProviderFailureClassifier;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.adapter.llm.Providers;

/**
 * Every provider's support with no chat model or API behind it, for tests that build the adapters
 * by hand. Errors, options and finish reasons read as they do in production, and no provider is
 * asked for limits.
 */
public final class OfflineProviders {

    private OfflineProviders() {
    }

    public static Providers all() {
        return new Providers(List.of(new AnthropicSupport(null), new OpenAiSupport(null), new OllamaSupport(null, null)));
    }

    public static ProviderSupport of(ModelProvider provider) {
        return all().require(provider);
    }

    public static ProviderFailureClassifier classifier() {
        return new ProviderFailureClassifier(all());
    }
}
