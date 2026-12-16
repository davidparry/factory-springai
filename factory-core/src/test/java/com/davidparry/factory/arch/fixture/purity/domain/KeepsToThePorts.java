package com.davidparry.factory.arch.fixture.purity.domain;

import java.time.Clock;
import java.time.Instant;

import com.davidparry.factory.domain.memory.WorkId;

/** A domain class that takes its time from a Clock and its ids from its caller. */
public final class KeepsToThePorts {

    private final Clock clock;

    public KeepsToThePorts(Clock clock) {
        this.clock = clock;
    }

    public String stamp(WorkId work) {
        Instant now = this.clock.instant();
        return work.value() + "@" + now;
    }
}
