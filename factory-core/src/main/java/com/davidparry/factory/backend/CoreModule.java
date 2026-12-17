package com.davidparry.factory.backend;

import java.util.Set;

/**
 * The backends core provides with no module packaged: {@code memory} for the memory parts and
 * spend, {@code local} for messages, archive and secrets, no event publisher, {@code phrases}
 * for a screen that only looks for instruction overrides from its fixed list, and {@code memory}
 * for the improvement replay and episodes.
 */
public final class CoreModule implements FactoryModule {

    public static final String NAME = "core";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM, LOCKS, SPEND, IMPROVEMENT, EPISODES -> Set.of("memory");
            case MESSAGES, ARCHIVE, SECRETS -> Set.of("local");
            case EVENTS -> Set.of();
            case SCREEN -> Set.of("phrases");
        };
    }
}
