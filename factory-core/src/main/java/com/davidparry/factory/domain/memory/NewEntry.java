package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * An entry to append: the slice it belongs to, the type its payload decodes to, and the payload.
 */
public record NewEntry(MemoryId slice, String type, String payload) {

    public NewEntry {
        Objects.requireNonNull(slice, "slice");
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("A memory entry needs a type");
        }
        Objects.requireNonNull(payload, "payload");
    }
}
