package com.davidparry.factory.domain.design;

/**
 * Reads the application a run points at. The graph asks this port and does not open the tree
 * itself. {@link #NONE} reports that the tree was not read, which is what a pass uses until a
 * reader is configured.
 */
public interface ApplicationReader {

    ApplicationRead read(String locator);

    /** A reader that never opens a tree. */
    ApplicationReader NONE = locator -> ApplicationRead.waiting("The application was not read");
}
