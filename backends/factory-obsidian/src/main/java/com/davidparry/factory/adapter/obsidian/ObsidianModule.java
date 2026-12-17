package com.davidparry.factory.adapter.obsidian;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/**
 * The obsidian module: long-term memory and episodes only, as notes in a vault folder. It brings no
 * Spring Boot auto-configuration of its own technology, so it has nothing for the filter to leave out.
 */
public final class ObsidianModule implements FactoryModule {

    @Override
    public String name() {
        return "obsidian";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return component == BackendComponent.LONG_TERM || component == BackendComponent.EPISODES
                ? Set.of("obsidian") : Set.of();
    }
}
