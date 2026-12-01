package com.davidparry.factory.adapter.llm;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The {@link ProviderSupport} of each provider. Two supports for one provider fail startup,
 * because which of them answered would depend on bean order, and so does a support that takes a key
 * no layer can set, because the key it meant would be dropped.
 */
public final class Providers {

    private final Map<ModelProvider, ProviderSupport> supports;

    public Providers(List<? extends ProviderSupport> supports) {
        Map<ModelProvider, ProviderSupport> byProvider = new EnumMap<>(ModelProvider.class);
        for (ProviderSupport support : supports) {
            Set<String> unknown = new TreeSet<>(support.keys());
            unknown.removeAll(ProviderSupport.OPTIONAL_KEYS);
            if (!unknown.isEmpty()) {
                throw new IllegalStateException("%s takes %s, which no layer sets; keys are %s".formatted(
                        support.getClass().getSimpleName(), unknown, new TreeSet<>(ProviderSupport.OPTIONAL_KEYS)));
            }
            ProviderSupport previous = byProvider.putIfAbsent(support.provider(), support);
            if (previous != null) {
                throw new IllegalStateException("Provider %s has two supports, %s and %s; keep one".formatted(
                        support.provider(), previous.getClass().getSimpleName(), support.getClass().getSimpleName()));
            }
        }
        this.supports = Collections.unmodifiableMap(byProvider);
    }

    /** The provider's support; fails naming the supported providers, and the module to package when one brings it. */
    public ProviderSupport require(ModelProvider provider) {
        ProviderSupport support = this.supports.get(provider);
        if (support == null) {
            String missing = "Provider %s has no ProviderSupport bean; supported providers are %s"
                    .formatted(provider, this.supports.keySet());
            throw new IllegalStateException(provider.module()
                    .map(module -> "%s. Build factory-app with -Dwith-%s".formatted(missing, module))
                    .orElse(missing));
        }
        return support;
    }

    /** Every support, in {@link ModelProvider} order. */
    public Collection<ProviderSupport> all() {
        return this.supports.values();
    }
}
