package com.davidparry.factory.backend;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;

/**
 * Adds {@code factory} to {@code /actuator/info}: the packaged backend modules under
 * {@code modules}, and under {@code backends} the backend each component uses, or the list of
 * event publishers.
 */
public final class BackendInfoContributor implements InfoContributor {

    private final BackendSelection selection;

    private final FactoryModules modules;

    public BackendInfoContributor(BackendSelection selection, FactoryModules modules) {
        this.selection = Objects.requireNonNull(selection, "selection");
        this.modules = Objects.requireNonNull(modules, "modules");
    }

    @Override
    public void contribute(Info.Builder builder) {
        Map<String, Object> backends = new LinkedHashMap<>();
        for (BackendChoice choice : this.selection.choices()) {
            backends.put(choice.component().id(), choice.component().many() ? choice.backends() : choice.backend());
        }
        builder.withDetail("factory", Map.of("modules", this.modules.names(), "backends", backends));
    }
}
