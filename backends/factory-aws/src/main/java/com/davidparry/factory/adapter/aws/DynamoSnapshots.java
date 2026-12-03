package com.davidparry.factory.adapter.aws;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;

import com.davidparry.factory.adapter.memory.SnapshotFields;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

/**
 * Embabel process snapshots in DynamoDB: each process's newest snapshot is one versioned document,
 * its fields in the head and its payload in the body. A save writes it only while the stored
 * version is still the one expected. Two sparse indexes find a parent's children and the waiting
 * processes; they are read eventually, so a reader checks each against the snapshot it names.
 */
public final class DynamoSnapshots implements AgentProcessSnapshotStore, SnapshotIndex {

    private final DynamoMemoryTables tables;

    public DynamoSnapshots(DynamoMemoryTables tables) {
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
        Objects.requireNonNull(snapshot, "snapshot");
        Map<String, AttributeValue> head = new LinkedHashMap<>(DynamoItems.item(SnapshotFields.head(snapshot)));
        head.put(DynamoMemoryTables.VERSION, AttributeValue.fromN(Long.toString(snapshot.getVersion())));
        if (snapshot.getStatus() == AgentProcessStatusCode.WAITING) {
            head.put(DynamoMemoryTables.WAITING, AttributeValue.fromS(AgentProcessStatusCode.WAITING.name()));
        }
        if (!this.tables.write(this.tables.snapshots(), snapshot.getProcessId(), expectedVersion, head,
                snapshot.getPayload(), "The snapshot of process " + snapshot.getProcessId())) {
            throw new AgentProcessPersistenceException("Cannot save snapshot for process [" + snapshot.getProcessId()
                    + "]: expected version [" + expectedVersion + "] is not the stored one", null);
        }
        return new StoredSnapshotMetadata(snapshot.getProcessId(), snapshot.getVersion(), snapshot.getUpdatedAt());
    }

    @Override
    public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
        DynamoMemoryTables.Versioned stored = this.tables.read(this.tables.snapshots(), processId);
        return stored == null ? null : SnapshotFields.read(DynamoItems.fields(stored.head()), stored.body());
    }

    @Override
    public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
        return this.tables.ids(this.tables.snapshots(), DynamoMemoryTables.BY_PARENT, DynamoMemoryTables.PARENT, parentId)
            .stream()
            .map(this::findLatestByProcessId)
            .filter(Objects::nonNull)
            .filter(snapshot -> parentId.equals(snapshot.getParentId()))
            .toList();
    }

    @Override
    public void delete(String processId) {
        this.tables.delete(this.tables.snapshots(), processId);
    }

    @Override
    public List<String> waiting() {
        return this.tables.ids(this.tables.snapshots(), DynamoMemoryTables.WAITING, DynamoMemoryTables.WAITING,
                AgentProcessStatusCode.WAITING.name());
    }
}
