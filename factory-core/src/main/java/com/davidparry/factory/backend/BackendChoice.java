package com.davidparry.factory.backend;

import java.util.List;
import java.util.Objects;

/**
 * The backends selected for one component and the setting that selected them.
 *
 * @param component what the backends serve
 * @param backends lower-case backend names; exactly one, except for events, where it may be empty
 * @param source the setting that held the value, or {@link #DEFAULT} when none did
 */
public record BackendChoice(BackendComponent component, List<String> backends, String source) {

    /** The {@link #source()} of a choice no setting made. */
    public static final String DEFAULT = "default";

    public BackendChoice {
        Objects.requireNonNull(component, "component");
        backends = List.copyOf(Objects.requireNonNull(backends, "backends"));
        Objects.requireNonNull(source, "source");
        if (!component.many() && backends.size() != 1) {
            throw new IllegalArgumentException(component.id() + " takes exactly one backend: " + backends);
        }
    }

    /** The one backend of a component that takes one. */
    public String backend() {
        if (this.component.many()) {
            throw new IllegalStateException(this.component.id() + " takes a list of backends");
        }
        return this.backends.getFirst();
    }

    /**
     * Whether {@code condition} holds: a backend name matches when it is selected, and
     * {@code !name} when it is not.
     */
    public boolean matches(String condition) {
        boolean negated = condition.startsWith("!");
        String name = BackendSelection.normalize(negated ? condition.substring(1) : condition);
        return this.backends.contains(name) != negated;
    }
}
