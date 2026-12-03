package com.davidparry.factory.adapter.memory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;

/**
 * Process snapshots in this JVM's memory, for local runs and tests. A run Embabel's runtime
 * repository has dropped is restored from here, and a save is refused unless the stored version is
 * the one it expects.
 */
public final class InMemorySnapshots implements AgentProcessSnapshotStore, SnapshotIndex {

    private final Map<String, SerializedAgentProcessSnapshot> latest = new ConcurrentHashMap<>();

    @Override
    public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
        Objects.requireNonNull(snapshot, "snapshot");
        this.latest.compute(snapshot.getProcessId(), (id, current) -> {
            Long stored = current == null ? null : current.getVersion();
            if (!Objects.equals(stored, expectedVersion)) {
                throw new AgentProcessPersistenceException("Snapshot of " + id + " is at version " + stored
                        + ", not " + expectedVersion, null);
            }
            return snapshot;
        });
        return new StoredSnapshotMetadata(snapshot.getProcessId(), snapshot.getVersion(), snapshot.getUpdatedAt());
    }

    @Override
    public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
        return this.latest.get(processId);
    }

    @Override
    public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
        return this.latest.values().stream().filter(snapshot -> parentId.equals(snapshot.getParentId())).toList();
    }

    @Override
    public void delete(String processId) {
        this.latest.remove(processId);
    }

    @Override
    public List<String> waiting() {
        return this.latest.values().stream()
                .filter(snapshot -> snapshot.getStatus() == AgentProcessStatusCode.WAITING)
                .map(SerializedAgentProcessSnapshot::getProcessId)
                .sorted()
                .toList();
    }
}
