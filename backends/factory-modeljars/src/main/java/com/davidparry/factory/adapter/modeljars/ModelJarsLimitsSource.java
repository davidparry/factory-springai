package com.davidparry.factory.adapter.modeljars;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import org.modeljars.ModelJarDescriptor;
import org.modeljars.ModelJarException;

import com.davidparry.factory.adapter.llm.DiscoveredLimits;
import com.davidparry.factory.adapter.llm.ModelLimitsSource;
import com.davidparry.factory.adapter.llm.ModelProvider;

/**
 * What a model's marker records, read without a network call: its context length, its capabilities,
 * its coordinate and the SHA-256 of its weights. ModelJars publishes no output limit and lists no
 * thinking capability, so {@code thinking} is reported for a model whose templates {@code think} can
 * switch.
 */
final class ModelJarsLimitsSource implements ModelLimitsSource {

    private final ModelJarsCatalog catalog;

    ModelJarsLimitsSource(ModelJarsCatalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.MODELJARS;
    }

    /**
     * The limits recorded by the marker whose full coordinate is {@code model}; for an alias, another
     * version or a name no marker has, it throws the error ModelJars throws for a missing marker, which
     * reads as a missing model.
     */
    @Override
    public Optional<DiscoveredLimits> discover(String model) {
        ModelJarDescriptor marker = this.catalog.marker(model)
            .orElseThrow(() -> new ModelJarException(ModelJarsSupport.NOT_FOUND + model));
        Set<String> capabilities = new TreeSet<>(marker.capabilities());
        if (this.catalog.switchesThinking(marker)) {
            capabilities.add("thinking");
        }
        return Optional.of(new DiscoveredLimits(marker.dimensions().contextLength().orElse(null), null, capabilities,
                marker.markerCoordinate().toString(), marker.sha256().map(ModelJarsSupport.DIGEST::concat).orElse(null)));
    }
}
