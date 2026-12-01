package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * A titled block of instructions from a pack's {@code skills/} folder, appended to the agent's
 * system prompt under {@code ## Skill: <title>}.
 *
 * <p>This is vendor-neutral on purpose. Anthropic's document skills (xlsx, pdf, ...) are a
 * provider feature and live in an adapter if we ever need them; they are not this type.
 */
public record Skill(SkillId id, String title, String body) {

    public Skill {
        Objects.requireNonNull(id, "id");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Skill " + id + " needs a title");
        }
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("Skill " + id + " needs a body");
        }
    }
}
