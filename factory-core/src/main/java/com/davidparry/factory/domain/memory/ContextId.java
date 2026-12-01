package com.davidparry.factory.domain.memory;

/**
 * Names memory that outlives a single work's board, such as everything learned about one product,
 * after Embabel's {@code ContextId}. A run lists the contexts it draws on and promotes to.
 */
public record ContextId(String value) {

    public static final int MAX_LENGTH = 200;

    public ContextId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A memory context needs an id");
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A memory context id is at most " + MAX_LENGTH + " characters");
        }
    }

    @Override
    public String toString() {
        return this.value;
    }
}
