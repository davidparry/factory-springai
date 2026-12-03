package com.davidparry.factory.adapter.memory;

/** Another writer saved the context after it was read, so this save is refused. */
public final class ContextConflictException extends RuntimeException {

    public ContextConflictException(String id, long expected) {
        super("Context " + id + " moved past version " + expected);
    }
}
