package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * One change a person makes to a {@link MemoryContext}, against the {@link MemoryContext#version()}
 * they read. A position is an entry's place in that version, oldest first, from zero.
 */
public sealed interface ContextEdit {

    /** An entry the person writes, after the others. */
    record Add(MemoryId slice, String type, String payload) implements ContextEdit {

        public Add {
            Objects.requireNonNull(slice, "slice");
            if (type == null || type.isBlank()) {
                throw new IllegalArgumentException("An added entry needs a type");
            }
            payload = said(payload, "An added entry");
        }
    }

    /** What the entry at {@code position} says instead. It keeps its place, slice, type and origin. */
    record Correct(int position, String payload) implements ContextEdit {

        public Correct {
            placed(position);
            payload = said(payload, "A correction");
        }
    }

    /** Removes the entry at {@code position}. */
    record Revoke(int position) implements ContextEdit {

        public Revoke {
            placed(position);
        }
    }

    private static void placed(int position) {
        if (position < 0) {
            throw new IllegalArgumentException("An entry's position is zero or more, not " + position);
        }
    }

    private static String said(String payload, String edit) {
        if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException(edit + " needs a payload");
        }
        return payload;
    }
}
