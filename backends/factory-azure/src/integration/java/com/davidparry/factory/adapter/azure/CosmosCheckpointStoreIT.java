package com.davidparry.factory.adapter.azure;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.graph.BoardCheckpointStore;
import com.davidparry.factory.contract.CheckpointStoreContract;
import com.davidparry.factory.domain.memory.MemoryStore;

import static org.assertj.core.api.Assertions.assertThat;

class CosmosCheckpointStoreIT extends CheckpointStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new CosmosMemoryStore(FlociAzure.freshContainers(), clock);
    }

    @Test
    void theLargestSnapshotFitsInADocumentAndABatch() {
        assertThat(BoardCheckpointStore.MAX_SNAPSHOT_BYTES).isLessThan(CosmosMemoryContainers.MAX_DOCUMENT_BYTES)
                .isLessThan(CosmosMemoryContainers.MAX_BATCH_BYTES);
    }
}
