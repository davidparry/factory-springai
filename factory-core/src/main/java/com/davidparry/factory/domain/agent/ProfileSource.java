package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

/**
 * The rules one profile file holds, such as the factory defaults or a project's overlay.
 *
 * @param name where the rules come from, such as {@code profiles/factory.yml}, said when one conflicts
 */
public record ProfileSource(String name, List<ProfileRule> rules) {

    public ProfileSource {
        Objects.requireNonNull(name, "name");
        rules = rules == null ? List.of() : List.copyOf(rules);
    }

    /** A source without rules. */
    public static ProfileSource empty(String name) {
        return new ProfileSource(name, List.of());
    }
}
