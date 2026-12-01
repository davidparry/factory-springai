package com.davidparry.factory.domain.run;

import java.util.Objects;

import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.memory.MemoryEntry;

/** A {@link StepAttempt} with the board entry that holds it. */
public record RecordedAttempt(MemoryEntry entry, StepAttempt attempt) {

    public RecordedAttempt {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(attempt, "attempt");
    }
}
