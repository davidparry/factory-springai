package com.davidparry.factory.adapter.azure;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;

import com.davidparry.factory.adapter.memory.SnapshotFields;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** The races a single Floci instance cannot be made to lose on cue. */
class CosmosSnapshotsTest {

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final CosmosMocks cosmos = new CosmosMocks();

    private final CosmosSnapshots snapshots = new CosmosSnapshots(this.cosmos.containers);

    @Test
    void aSaveThatLosesTheReplaceToAnotherWriterIsRefused() {
        CosmosMocks.reads(this.cosmos.snapshots, "work-1", CosmosMocks.stored(stored(1), "e1"));
        given(this.cosmos.snapshots.replaceItem(anyMap(), anyString(), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(CosmosMocks.error(412, 0));

        assertThatThrownBy(() -> this.snapshots.save(snapshot(2), 1L))
                .isInstanceOf(AgentProcessPersistenceException.class)
                .hasMessageContaining("work-1");
    }

    @Test
    void aSaveExpectingAProcessThatIsGoneIsRefusedWithoutWriting() {
        CosmosMocks.reads(this.cosmos.snapshots, "work-1", (CosmosMemoryContainers.Stored) null);

        assertThatThrownBy(() -> this.snapshots.save(snapshot(2), 1L))
                .isInstanceOf(AgentProcessPersistenceException.class);
        verify(this.cosmos.snapshots, never()).replaceItem(anyMap(), anyString(), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class));
    }

    private static Map<String, Object> stored(long version) {
        return new LinkedHashMap<>(SnapshotFields.write(snapshot(version)));
    }

    private static SerializedAgentProcessSnapshot snapshot(long version) {
        return new SerializedAgentProcessSnapshot("work-1", null, "factory-pass", AgentProcessStatusCode.RUNNING, version,
                MediaType.APPLICATION_JSON, "{}".getBytes(), NOW, NOW, Map.of());
    }
}
