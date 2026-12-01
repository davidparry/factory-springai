package com.davidparry.factory.backend;

/** A setting names a backend no packaged module provides for it. */
public class BackendNotPackagedException extends IllegalStateException {

    private final String description;

    private final String action;

    BackendNotPackagedException(String description, String action) {
        super(description + "\n" + action);
        this.description = description;
        this.action = action;
    }

    /** Which setting names which backend, and what is packaged instead. */
    public String description() {
        return this.description;
    }

    /** How to fix it: the module to build in, or the backends to choose from. */
    public String action() {
        return this.action;
    }
}
