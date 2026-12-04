package com.davidparry.factory.domain.memory;

import java.util.Locale;
import java.util.Objects;

/**
 * Who put an object on a run's blackboard: an agent, a named source such as the memory context an
 * answer was copied from, or a human.
 *
 * <p>A human producer never carries a personal identifier. A run's objects outlive it in its
 * snapshot, its contexts and the archive, so an email address here would be retained as long as
 * the work is.
 */
public record Producer(Kind kind, String name) {

    static final String HUMAN = "human";

    public enum Kind {
        AGENT, SOURCE, HUMAN
    }

    public Producer {
        Objects.requireNonNull(kind, "kind");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A producer needs a name");
        }
        name = name.trim();
        if (kind == Kind.HUMAN && !HUMAN.equals(name)) {
            throw new IllegalArgumentException("A human producer carries no identifier; use Producer.human()");
        }
    }

    public static Producer agent(String agentId) {
        return new Producer(Kind.AGENT, agentId);
    }

    public static Producer source(String name) {
        return new Producer(Kind.SOURCE, name);
    }

    public static Producer human() {
        return new Producer(Kind.HUMAN, HUMAN);
    }

    @Override
    public String toString() {
        return this.kind.name().toLowerCase(Locale.ROOT) + ":" + this.name;
    }
}
