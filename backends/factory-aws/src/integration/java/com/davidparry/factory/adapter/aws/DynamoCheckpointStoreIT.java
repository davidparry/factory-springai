package com.davidparry.factory.adapter.aws;

import java.time.Clock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.graph.BoardCheckpointStore;
import com.davidparry.factory.contract.CheckpointStoreContract;
import com.davidparry.factory.domain.memory.MemoryStore;

import static org.assertj.core.api.Assertions.assertThat;

class DynamoCheckpointStoreIT extends CheckpointStoreContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new DynamoMemoryStore(this.opened.add(FlociAws.freshTables()), clock);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }

    @Test
    void theLargestSnapshotFitsInAnItem() {
        assertThat(BoardCheckpointStore.MAX_SNAPSHOT_BYTES).isLessThan(DynamoMemoryTables.MAX_ITEM_BYTES);
    }
}
