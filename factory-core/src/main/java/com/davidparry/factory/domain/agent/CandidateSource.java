package com.davidparry.factory.domain.agent;

import java.util.Collection;

/**
 * Where a prompt's memory comes from. The {@link MemoryComposer} asks each source in turn, so a new
 * kind of memory is a new source, not a change to the planner.
 */
public interface CandidateSource {

    /** The candidates this source offers {@code query}'s call, in the order it ranks them. */
    CandidateOffer offer(MemoryQuery query);

    /**
     * Whether two of this source's candidates may say the same thing, as two board entries may. A
     * candidate that repeats another source's is always left out.
     */
    default boolean keepsRepeats() {
        return false;
    }

    /** The candidates, by id, that an answered call was shown; other sources' ids are among them. */
    default void shown(Collection<String> ids) {
    }
}
