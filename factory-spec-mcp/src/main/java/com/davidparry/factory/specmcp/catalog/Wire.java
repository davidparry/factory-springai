package com.davidparry.factory.specmcp.catalog;

/** An enum whose constants a spec file holds as their names in lower case. */
public interface Wire {

    /** The constant's name. */
    String name();

    /** The constant as a spec file holds it. */
    default String wire() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
