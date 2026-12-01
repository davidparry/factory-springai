package com.davidparry.factory.contract;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.domain.memory.ContextLocks;

class InMemoryContextLocksTest extends ContextLocksContract {

    @Override
    protected ContextLocks newLocks() {
        return new InMemoryContextLocks();
    }

    @Test
    void anotherThreadOnTheSameLocksWaitsForTheHolder() throws Exception {
        ContextLocks locks = newLocks();

        waitsForTheHolder(locks, locks, Duration.ofMillis(200));
    }
}
