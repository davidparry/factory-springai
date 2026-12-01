package com.davidparry.factory.adapter.modeljars.fixture;

import java.util.Optional;

import org.modeljars.ModelJar;
import org.modeljars.ModelJarDescriptor;
import org.modeljars.ModelJarRegistry;

/** A module class that looks a marker up itself, where an alias or another version would match too. */
public final class ReadsMarkersBesideTheCatalog {

    public Optional<ModelJarDescriptor> marker(String name) {
        return ModelJarRegistry.fromClasspath().resolve(ModelJar.of(name));
    }
}
