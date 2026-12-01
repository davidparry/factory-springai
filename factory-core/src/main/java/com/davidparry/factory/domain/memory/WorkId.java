package com.davidparry.factory.domain.memory;

/**
 * Identifies one piece of work whose memories an agent may read and write.
 */
public record WorkId(String value) {

    public WorkId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A work id is required");
        }
        value = value.trim();
    }

    @Override
    public String toString() {
        return this.value;
    }
}
