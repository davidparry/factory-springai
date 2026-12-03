package com.davidparry.factory.adapter.memory;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;

/**
 * A backend's snapshot store and index, whose failures name the process they were reading or
 * writing and keep the driver's error as their cause, but never quote a payload. A refusal the
 * store means, a version that moved or a snapshot over a size limit, is passed on as it is.
 */
public final class CheckedSnapshots implements AgentProcessSnapshotStore, SnapshotIndex {

    private final AgentProcessSnapshotStore store;

    private final SnapshotIndex index;

    public CheckedSnapshots(AgentProcessSnapshotStore store, SnapshotIndex index) {
        this.store = Objects.requireNonNull(store, "store");
        this.index = Objects.requireNonNull(index, "index");
    }

    /** A store that is its own index. */
    public static <S extends AgentProcessSnapshotStore & SnapshotIndex> CheckedSnapshots of(S store) {
        return new CheckedSnapshots(store, store);
    }

    @Override
    public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
        Objects.requireNonNull(snapshot, "snapshot");
        return call("The snapshot of process '%s' could not be written".formatted(snapshot.getProcessId()),
                () -> this.store.save(snapshot, expectedVersion));
    }

    @Override
    public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
        return call("The snapshot of process '%s' could not be read".formatted(processId),
                () -> this.store.findLatestByProcessId(processId));
    }

    @Override
    public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
        return call("The snapshots of the children of process '%s' could not be read".formatted(parentId),
                () -> this.store.findByParentId(parentId));
    }

    @Override
    public void delete(String processId) {
        call("The snapshot of process '%s' could not be deleted".formatted(processId), () -> {
            this.store.delete(processId);
            return null;
        });
    }

    @Override
    public List<String> waiting() {
        return call("The waiting processes could not be listed", this.index::waiting);
    }

    static <T> T call(String failure, Supplier<T> body) {
        try {
            return body.get();
        }
        catch (AgentProcessPersistenceException | ContextConflictException | IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(failure + " (" + ex.getClass().getSimpleName() + ")", ex);
        }
    }
}
