package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.MemoryStoreContract;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JdbcMemoryStoreIT extends MemoryStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return JdbcMemoryDatabase.memoryStore(clock);
    }

    @Test
    void aFailedWriteNamesTheWorkAndNotThePayload() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        NewEntry tooWide = new NewEntry(MemoryId.PRIOR_QA, "x".repeat(200), "SECRET_PAYLOAD");

        assertThatThrownBy(() -> store.append(WORK, 0, READINESS, List.of(tooWide)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("work-1")
                .hasMessageNotContaining("SECRET_PAYLOAD");
    }
}
