package com.davidparry.factory.domain.agent;

/**
 * The name of a skill: its file name in the pack's {@code skills/} folder without {@code .md}, as
 * the pack lists it under {@code skills:}.
 */
public record SkillId(String value) {

    public SkillId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A skill needs an id");
        }
        value = value.trim();
    }

    @Override
    public String toString() {
        return this.value;
    }
}
