package com.davidparry.factory.arch.fixture;

/** A class that reads the system clock instead of the injected one. */
public final class ReadsTheSystemClock {

    public long stamp() {
        return System.currentTimeMillis();
    }
}
