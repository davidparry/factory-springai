package com.davidparry.factory.specmcp.catalog;

/**
 * One spec document of a catalog and where it lives, relative to the directory of the root document:
 * {@code requirements.json} for the root, {@code payments.json} for a file beside it.
 */
public record SpecFile(String path, Spec spec) {

    /** A copy that shares nothing with this one. */
    public SpecFile copy() {
        return new SpecFile(this.path, this.spec.copy());
    }
}
