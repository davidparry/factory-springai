package com.davidparry.factory.contract;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryStore;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class InMemoryMemoryStoreTest extends MemoryStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new InMemoryMemoryStore(clock);
    }

    @Test
    void needsAClockToStampEntries() {
        assertThatNullPointerException().isThrownBy(() -> new InMemoryMemoryStore(null)).withMessage("clock");
    }
}
