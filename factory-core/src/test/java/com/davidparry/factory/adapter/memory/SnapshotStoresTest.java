package com.davidparry.factory.adapter.memory;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SnapshotStoresTest {

    private static final Instant CREATED = Instant.parse("2026-10-01T12:00:00Z");

    @Test
    void aSnapshotReadsBackFromItsFields() {
        SerializedAgentProcessSnapshot snapshot = snapshot("REQ-1", "REQ-0", AgentProcessStatusCode.WAITING, 3);

        Map<String, String> fields = SnapshotFields.write(snapshot);

        assertThat(fields).containsEntry(SnapshotFields.PROCESS_ID, "REQ-1")
                .containsEntry(SnapshotFields.PARENT_ID, "REQ-0")
                .containsEntry(SnapshotFields.STATUS, "WAITING")
                .containsEntry(SnapshotFields.VERSION, "3")
                .containsEntry(SnapshotFields.METADATA, "{\"owner\":\"dana\"}");
        assertThat(SnapshotFields.read(fields)).usingRecursiveComparison().ignoringFields("contentType")
                .isEqualTo(snapshot);
        assertThat(SnapshotFields.read(fields).getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(SnapshotFields.read(SnapshotFields.head(snapshot), snapshot.getPayload()))
                .usingRecursiveComparison().ignoringFields("contentType").isEqualTo(snapshot);
    }

    @Test
    void aSnapshotWithoutAParentOrMetadataHasNeither() {
        SerializedAgentProcessSnapshot orphan = snapshot("REQ-1", null, AgentProcessStatusCode.COMPLETED, 1);
        Map<String, Object> fields = new java.util.LinkedHashMap<>(SnapshotFields.write(orphan));

        assertThat(fields).doesNotContainKey(SnapshotFields.PARENT_ID);
        fields.put(SnapshotFields.PARENT_ID, "");
        fields.remove(SnapshotFields.METADATA);
        fields.put(SnapshotFields.VERSION, 1L);
        SerializedAgentProcessSnapshot read = SnapshotFields.read(fields);

        assertThat(read.getParentId()).isNull();
        assertThat(read.getMetadata()).isEmpty();
        assertThat(read.getVersion()).isEqualTo(1);
    }

    @Test
    void aStoredSnapshotMissingAFieldIsRefused() {
        Map<String, String> fields = new java.util.LinkedHashMap<>(SnapshotFields.write(
                snapshot("REQ-1", null, AgentProcessStatusCode.WAITING, 1)));
        fields.remove(SnapshotFields.AGENT_NAME);

        assertThatThrownBy(() -> SnapshotFields.read(fields)).isInstanceOf(IllegalStateException.class)
                .hasMessage("A stored snapshot has no agentName");
    }

    @Test
    void theInMemoryStoreSavesOnlyAtTheVersionItExpects() {
        InMemorySnapshots store = new InMemorySnapshots();

        StoredSnapshotMetadata saved = store.save(snapshot("REQ-2", null, AgentProcessStatusCode.WAITING, 1), null);
        store.save(snapshot("REQ-1", null, AgentProcessStatusCode.WAITING, 1), null);
        store.save(snapshot("REQ-3", "REQ-1", AgentProcessStatusCode.COMPLETED, 1), null);
        store.save(snapshot("REQ-2", null, AgentProcessStatusCode.WAITING, 2), 1L);

        assertThat(saved.getVersion()).isEqualTo(1);
        assertThatThrownBy(() -> store.save(snapshot("REQ-2", null, AgentProcessStatusCode.COMPLETED, 3), 1L))
                .isInstanceOf(AgentProcessPersistenceException.class)
                .hasMessageContaining("is at version 2, not 1");
        assertThat(store.findLatestByProcessId("REQ-2").getVersion()).isEqualTo(2);
        assertThat(store.findLatestByProcessId("REQ-9")).isNull();
        assertThat(store.findByParentId("REQ-1")).extracting(SerializedAgentProcessSnapshot::getProcessId)
                .containsExactly("REQ-3");
        assertThat(store.waiting()).containsExactly("REQ-1", "REQ-2");

        store.delete("REQ-1");

        assertThat(store.waiting()).containsExactly("REQ-2");
    }

    @Test
    void aBackendFailureNamesTheProcessAndKeepsItsCause() {
        Broken broken = new Broken(new IllegalStateException("connection reset"));
        CheckedSnapshots checked = CheckedSnapshots.of(broken);
        SerializedAgentProcessSnapshot snapshot = snapshot("REQ-1", null, AgentProcessStatusCode.WAITING, 1);

        assertThatThrownBy(() -> checked.save(snapshot, null))
                .hasMessage("The snapshot of process 'REQ-1' could not be written (IllegalStateException)")
                .hasCause(broken.failure);
        assertThatThrownBy(() -> checked.findLatestByProcessId("REQ-1"))
                .hasMessageStartingWith("The snapshot of process 'REQ-1' could not be read");
        assertThatThrownBy(() -> checked.findByParentId("REQ-0"))
                .hasMessageStartingWith("The snapshots of the children of process 'REQ-0' could not be read");
        assertThatThrownBy(() -> checked.delete("REQ-1"))
                .hasMessageStartingWith("The snapshot of process 'REQ-1' could not be deleted");
        assertThatThrownBy(checked::waiting).hasMessageStartingWith("The waiting processes could not be listed");
    }

    @Test
    void aRefusalTheStoreMeansIsPassedOnAsItIs() {
        for (RuntimeException refusal : List.of(new AgentProcessPersistenceException("moved", null),
                new ContextConflictException("ctx", 2), new IllegalArgumentException("too big"))) {
            CheckedSnapshots checked = CheckedSnapshots.of(new Broken(refusal));

            assertThatThrownBy(() -> checked.findLatestByProcessId("REQ-1")).isSameAs(refusal);
        }
        InMemorySnapshots store = new InMemorySnapshots();
        CheckedSnapshots checked = new CheckedSnapshots(store, store);
        checked.save(snapshot("REQ-1", null, AgentProcessStatusCode.WAITING, 1), null);
        assertThat(checked.findLatestByProcessId("REQ-1").getVersion()).isEqualTo(1);
        assertThat(checked.findByParentId("REQ-0")).isEmpty();
        assertThat(checked.waiting()).containsExactly("REQ-1");
        checked.delete("REQ-1");
        assertThat(checked.findLatestByProcessId("REQ-1")).isNull();
    }

    private static SerializedAgentProcessSnapshot snapshot(String id, String parent, AgentProcessStatusCode status,
            long version) {
        return new SerializedAgentProcessSnapshot(id, parent, "factory-pass", status, version,
                MediaType.APPLICATION_JSON, ("{\"process\":\"" + id + "\"}").getBytes(), CREATED,
                CREATED.plusSeconds(version), Map.of("owner", "dana"));
    }

    /** A store and index whose every call fails with {@code failure}. */
    private record Broken(RuntimeException failure) implements AgentProcessSnapshotStore, SnapshotIndex {

        @Override
        public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
            throw this.failure;
        }

        @Override
        public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
            throw this.failure;
        }

        @Override
        public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
            throw this.failure;
        }

        @Override
        public void delete(String processId) {
            throw this.failure;
        }

        @Override
        public List<String> waiting() {
            throw this.failure;
        }
    }
}
