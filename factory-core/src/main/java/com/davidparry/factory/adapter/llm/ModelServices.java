package com.davidparry.factory.adapter.llm;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.embabel.agent.spi.LlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;

import com.davidparry.factory.domain.agent.ModelRole;

/**
 * The Embabel {@link LlmService} for each configured model, built once by its provider's
 * {@link ProviderModels}, and the {@link LlmOptions} that call it as configured. A model whose
 * provider has no bean, or whose spend budget has no prices, fails startup.
 */
public final class ModelServices {

    private final Map<ModelProvider, ProviderModels> providers;

    private final Map<String, ModelPrices> prices;

    private final Map<String, LlmService<?>> built = new ConcurrentHashMap<>();

    public ModelServices(List<ProviderModels> providers, Map<String, ModelPrices> prices) {
        Map<ModelProvider, ProviderModels> byProvider = new EnumMap<>(ModelProvider.class);
        for (ProviderModels provider : providers) {
            if (byProvider.put(provider.provider(), provider) != null) {
                throw new IllegalStateException("Two beans build models for " + provider.provider());
            }
        }
        this.providers = Map.copyOf(byProvider);
        this.prices = Map.copyOf(prices);
    }

    /**
     * Fails when a model {@code catalog} can call has no provider bean to build it, or its provider
     * cannot serve it as configured.
     */
    public void requireBuildable(ModelCatalog catalog) {
        for (ModelSettings settings : catalog.all()) {
            provider(settings).check(settings, "factory.models: " + settings.model());
        }
    }

    /** Fails when a model with a spend budget has no prices to count it at. */
    public void requirePriced(Set<String> budgeted) {
        for (String model : budgeted.stream().sorted().toList()) {
            if (!this.prices.containsKey(model)) {
                throw new IllegalStateException("A spend budget on %s needs its prices: set factory.models.prices.[%s]"
                        .formatted(model, model));
            }
        }
    }

    /** The service that calls {@code settings}' model. */
    public LlmService<?> service(ModelSettings settings) {
        String key = "%s|%s|%s|%s|%s".formatted(settings.provider(), settings.model(), settings.numCtx(),
                settings.think(), settings.seed());
        return this.built.computeIfAbsent(key, ignored -> provider(settings).build(settings, pricing(settings)));
    }

    /** The options that call {@code settings}' model for an agent on {@code role}. */
    public LlmOptions options(ModelSettings settings, ModelRole role) {
        LlmOptions options = new LlmOptions().withTemperature(role.resolveTemperature(settings.temperature()));
        if (settings.maxTokens() != null) {
            options = options.withMaxTokens(settings.maxTokens());
        }
        if (role != ModelRole.DECISION && settings.topP() != null) {
            options = options.withTopP(settings.topP());
        }
        if (role != ModelRole.DECISION && settings.topK() != null) {
            options = options.withTopK(settings.topK());
        }
        return provider(settings).tune(options, settings);
    }

    /** Embabel's OpenAI factory needs a pricing model, so a model with no prices here is counted as free. */
    private PricingModel pricing(ModelSettings settings) {
        ModelPrices priced = this.prices.get(settings.model());
        return priced != null ? priced.pricing() : PricingModel.getALL_YOU_CAN_EAT();
    }

    private ProviderModels provider(ModelSettings settings) {
        ProviderModels found = this.providers.get(Objects.requireNonNull(settings.provider(), "provider"));
        if (found == null) {
            throw new IllegalStateException("Model %s is on %s, which is not configured here; configure the provider or pick another model"
                    .formatted(settings.model(), settings.provider().name().toLowerCase(Locale.ROOT)));
        }
        return found;
    }
}
