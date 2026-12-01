package com.davidparry.factory.contract.fixture;

import java.time.Clock;
import java.time.Instant;

import com.davidparry.factory.domain.memory.WorkId;

/** A module class that uses core and the JDK only, and reads time from the Clock it is given. */
public final class KeepsTheRules {

    public Instant stamp(Clock clock, String work) {
        new WorkId(work);
        return clock.instant();
    }
}
