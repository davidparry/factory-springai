package com.davidparry.factory.contract.fixture;

import java.time.Instant;

/** A module class that reads the system clock instead of the injected one. */
public final class ReadsTheSystemClock {

    public Instant stamp() {
        return Instant.now();
    }
}
