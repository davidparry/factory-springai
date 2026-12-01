package com.davidparry.factory.domain.improvement;

import java.util.Objects;

/**
 * One replay row before the store numbers it. {@code agent} is the agent whose conversation this
 * belongs to, or {@code null} for a screen decision that happened before any agent ran.
 */
public record TurnDraft(String agent, Integer attempt, String parentAgent, String model, TurnKind kind,
        String payload) {

    public TurnDraft {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(payload, "payload");
        if (attempt != null && attempt < 1) {
            throw new IllegalArgumentException("Attempts are numbered from 1, not " + attempt);
        }
    }
}
