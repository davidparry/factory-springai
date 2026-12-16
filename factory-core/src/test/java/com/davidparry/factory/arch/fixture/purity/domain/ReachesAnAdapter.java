package com.davidparry.factory.arch.fixture.purity.domain;

import java.time.Clock;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryStore;

/** A domain class that builds its own adapter instead of taking the port. */
public final class ReachesAnAdapter {

    public MemoryStore board(Clock clock) {
        return new InMemoryMemoryStore(clock);
    }
}
