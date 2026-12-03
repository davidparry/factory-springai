package com.davidparry.factory.adapter.azure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.azure.cosmos.models.SqlParameter;
import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;

import com.davidparry.factory.adapter.memory.SnapshotFields;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

/**
 * Embabel process snapshots in Cosmos DB: one document per process, its newest snapshot, whose id
 * is the process id. A save replaces it only while the stored version is still the one expected,
 * with the ETag it was read with.
 */
public final class CosmosSnapshots implements AgentProcessSnapshotStore, SnapshotIndex {

    private final CosmosMemoryContainers containers;

    public CosmosSnapshots(CosmosMemoryContainers containers) {
        this.containers = Objects.requireNonNull(containers, "containers");
    }

    @Override
    public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
        Objects.requireNonNull(snapshot, "snapshot");
        Map<String, Object> document = document(snapshot);
        String what = "The snapshot of process " + snapshot.getProcessId();
        boolean saved;
        if (expectedVersion == null) {
            saved = this.containers.create(this.containers.snapshots(), document, what);
        }
        else {
            CosmosMemoryContainers.Stored stored = this.containers.read(this.containers.snapshots(),
                    snapshot.getProcessId());
            saved = stored != null && expectedVersion.toString().equals(String.valueOf(
                    stored.document().get(SnapshotFields.VERSION)))
                    && this.containers.replace(this.containers.snapshots(), document, stored.etag(), what);
        }
        if (!saved) {
            throw new AgentProcessPersistenceException("Cannot save snapshot for process [" + snapshot.getProcessId()
                    + "]: expected version [" + expectedVersion + "] is not the stored one", null);
        }
        return new StoredSnapshotMetadata(snapshot.getProcessId(), snapshot.getVersion(), snapshot.getUpdatedAt());
    }

    @Override
    public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
        CosmosMemoryContainers.Stored stored = this.containers.read(this.containers.snapshots(), processId);
        return stored == null ? null : SnapshotFields.read(stored.document());
    }

    @Override
    public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
        return this.containers.query(this.containers.snapshots(), CosmosMemoryContainers.DOCUMENT,
                "SELECT * FROM c WHERE c.parentId = @parent ORDER BY c.id", new SqlParameter("@parent", parentId))
            .stream()
            .map(SnapshotFields::read)
            .toList();
    }

    @Override
    public void delete(String processId) {
        this.containers.delete(this.containers.snapshots(), processId);
    }

    @Override
    public List<String> waiting() {
        return this.containers.query(this.containers.snapshots(), String.class,
                "SELECT VALUE c.id FROM c WHERE c.status = @status ORDER BY c.id",
                new SqlParameter("@status", AgentProcessStatusCode.WAITING.name()));
    }

    private static Map<String, Object> document(SerializedAgentProcessSnapshot snapshot) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("id", snapshot.getProcessId());
        document.putAll(SnapshotFields.write(snapshot));
        return document;
    }
}
