package com.davidparry.factory.contract;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;

import com.davidparry.factory.adapter.memory.SnapshotIndex;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What every store of Embabel process snapshots must do: keep each process's newest snapshot, write
 * one only while the stored version is the one expected, find a parent's children, and list the
 * processes that are waiting. Each backend's test extends this class and supplies a store on a
 * reachable backend through {@link #newStore()}. A snapshot's metadata is not part of the contract,
 * because Embabel's own jdbc store does not keep it.
 */
public abstract class SnapshotStoreContract<S extends AgentProcessSnapshotStore & SnapshotIndex> {

    protected static final Instant CREATED = Instant.parse("2026-10-01T00:00:00Z");

    /** A store, which is also its own index, on a reachable backend. */
    protected abstract S newStore();

    @Test
    void keepsTheNewestSnapshotOfAProcess() {
        var store = newStore();
        String id = unique("process");
        SerializedAgentProcessSnapshot first = snapshot(id, null, AgentProcessStatusCode.RUNNING, 1, "first");
        assertThat(store.save(first, null).getVersion()).isEqualTo(1);
        SerializedAgentProcessSnapshot second = snapshot(id, null, AgentProcessStatusCode.COMPLETED, 2, "second");
        store.save(second, 1L);

        assertThat(store.findLatestByProcessId(id)).isEqualTo(second);
    }

    @Test
    void refusesASecondFirstSnapshot() {
        var store = newStore();
        String id = unique("process");
        store.save(snapshot(id, null, AgentProcessStatusCode.RUNNING, 1, "first"), null);

        assertThatThrownBy(() -> store.save(snapshot(id, null, AgentProcessStatusCode.RUNNING, 1, "again"), null))
            .isInstanceOf(AgentProcessPersistenceException.class);
        assertThat(new String(store.findLatestByProcessId(id).getPayload())).isEqualTo("first");
    }

    @Test
    void refusesASnapshotWrittenFromAnOlderVersion() {
        var store = newStore();
        String id = unique("process");
        store.save(snapshot(id, null, AgentProcessStatusCode.RUNNING, 1, "first"), null);
        store.save(snapshot(id, null, AgentProcessStatusCode.WAITING, 2, "second"), 1L);

        assertThatThrownBy(() -> store.save(snapshot(id, null, AgentProcessStatusCode.COMPLETED, 2, "stale"), 1L))
            .isInstanceOf(AgentProcessPersistenceException.class);
        assertThatThrownBy(() -> store.save(snapshot(unique("process"), null, AgentProcessStatusCode.RUNNING, 2, "x"),
                1L))
            .isInstanceOf(AgentProcessPersistenceException.class);
        assertThat(new String(store.findLatestByProcessId(id).getPayload())).isEqualTo("second");
    }

    @Test
    void knowsNothingOfAProcessItNeverSaw() {
        assertThat((Object) newStore().findLatestByProcessId(unique("process"))).isNull();
    }

    @Test
    void findsTheChildrenOfAParent() {
        var store = newStore();
        String parent = unique("parent");
        String first = parent + "-a";
        String second = parent + "-b";
        store.save(snapshot(first, parent, AgentProcessStatusCode.COMPLETED, 1, "a"), null);
        store.save(snapshot(second, parent, AgentProcessStatusCode.RUNNING, 1, "b"), null);
        store.save(snapshot(unique("other"), unique("parent"), AgentProcessStatusCode.RUNNING, 1, "c"), null);

        assertThat(store.findByParentId(parent)).extracting(SerializedAgentProcessSnapshot::getProcessId)
            .containsExactlyInAnyOrder(first, second);
    }

    @Test
    void deletesAProcess() {
        var store = newStore();
        String id = unique("process");
        store.save(snapshot(id, null, AgentProcessStatusCode.WAITING, 1, "waiting"), null);

        store.delete(id);
        store.delete(id);

        assertThat((Object) store.findLatestByProcessId(id)).isNull();
        assertThat(store.waiting()).doesNotContain(id);
        store.save(snapshot(id, null, AgentProcessStatusCode.RUNNING, 1, "again"), null);
        assertThat(new String(store.findLatestByProcessId(id).getPayload())).isEqualTo("again");
    }

    @Test
    void forgetsADeletedChild() {
        var store = newStore();
        String parent = unique("parent");
        String kept = parent + "-a";
        String deleted = parent + "-b";
        store.save(snapshot(kept, parent, AgentProcessStatusCode.COMPLETED, 1, "a"), null);
        store.save(snapshot(deleted, parent, AgentProcessStatusCode.WAITING, 1, "b"), null);

        store.delete(deleted);

        assertThat(store.findByParentId(parent)).extracting(SerializedAgentProcessSnapshot::getProcessId)
            .containsExactly(kept);
        assertThat(store.waiting()).doesNotContain(deleted);
    }

    @Test
    void listsTheProcessesThatAreWaiting() {
        var store = newStore();
        String waiting = unique("waiting");
        String done = unique("done");
        store.save(snapshot(waiting, null, AgentProcessStatusCode.WAITING, 1, "w"), null);
        store.save(snapshot(done, null, AgentProcessStatusCode.WAITING, 1, "d"), null);
        store.save(snapshot(done, null, AgentProcessStatusCode.COMPLETED, 2, "d"), 1L);

        List<String> listed = store.waiting();

        assertThat(listed).contains(waiting).doesNotContain(done);
        assertThat(listed).isSorted();
    }

    @Test
    void keepsAPayloadOfAMegabyte() {
        var store = newStore();
        String id = unique("process");
        byte[] payload = new byte[1024 * 1024];
        new Random(7).nextBytes(payload);
        SerializedAgentProcessSnapshot large = new SerializedAgentProcessSnapshot(id, null, "factory-pass",
                AgentProcessStatusCode.WAITING, 1, MediaType.APPLICATION_JSON, payload, CREATED, CREATED, Map.of());
        store.save(large, null);

        assertThat(store.findLatestByProcessId(id).getPayload()).isEqualTo(payload);
    }

    protected static SerializedAgentProcessSnapshot snapshot(String id, String parent, AgentProcessStatusCode status,
            long version, String payload) {
        return new SerializedAgentProcessSnapshot(id, parent, "factory-pass", status, version,
                MediaType.APPLICATION_JSON, payload.getBytes(), CREATED, CREATED.plusSeconds(version), Map.of());
    }
}
