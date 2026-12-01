package com.davidparry.factory.domain.run;

import java.util.Optional;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * Stores the completed board slices for one work as one object. Local runs keep a no-op: the board
 * itself is the record.
 */
public interface RunArchive {

    /** Keeps {@code body}, a completed run's board snapshot, as the archive of {@code work}. */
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
