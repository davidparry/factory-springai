package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Optional;

/**
 * What makes a component draft usable: at least one component, and every component citing at least
 * one requirement id that appears in the requirements text.
 */
public final class DesignGuard {

    private DesignGuard() {
    }

    /**
     * Why {@code draft} is not usable against {@code requirements}, or empty when it is. With no
     * requirements text the ids are only checked for being there.
     */
    public static Optional<String> problem(ComponentDraft draft, String requirements) {
        Objects.requireNonNull(draft, "draft");
        if (draft.components().isEmpty()) {
            return Optional.of("a draft needs a component");
        }
        for (ComponentDraft.Component component : draft.components()) {
            if (component.requirementIds().isEmpty()) {
                return Optional.of(component.id() + " cites no requirement");
            }
            if (requirements == null) {
                continue;
            }
            for (String id : component.requirementIds()) {
                if (id.isBlank() || !requirements.contains(id)) {
                    return Optional.of(id + " is not in the requirements");
                }
            }
        }
        return Optional.empty();
    }
}
