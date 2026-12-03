package com.davidparry.factory.adapter.modeljars;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/**
 * The modeljars module: a model provider, which runs models inside this JVM as Embabel LLM
 * services, and the screen's decision service, which judges text sent to the factory the same way. It brings no Spring Boot
 * auto-configuration of its own technology, so it has nothing for the filter to leave out.
 */
public final class ModelJarsModule implements FactoryModule {

    static final String NAME = "modeljars";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return component == BackendComponent.SCREEN ? Set.of(NAME) : Set.of();
    }
}
