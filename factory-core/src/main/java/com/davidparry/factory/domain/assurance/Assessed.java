package com.davidparry.factory.domain.assurance;

/** A review that may carry the scores behind its verdict. */
public interface Assessed<T> {

    /** The scores, or null when the reviewer gave none. */
    Assessment assessment();

    /**
     * This review held to {@code threshold}: the scores carry it, and an approval whose scores fall
     * short becomes a request for changes.
     */
    T heldTo(int threshold);
}
