package com.davidparry.factory.domain.run;

import java.util.Optional;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * Stores what a completed run's blackboard held for one work as one object. Local runs keep a no-op:
 * the run's process is the record.
 */
public interface RunArchive {

    /** Keeps {@code body}, a summary of a completed run and its blackboard, as the archive of {@code work}. */
    void store(WorkId work, String body);

    /** The body stored for {@code work}, or empty when there is none. */
    Optional<String> read(WorkId work);

    /** An archive that keeps nothing, for local runs. */
    static RunArchive none() {
        return new RunArchive() {
            @Override
            public void store(WorkId work, String body) {
            }

            @Override
            public Optional<String> read(WorkId work) {
                return Optional.empty();
            }
        };
    }
}
