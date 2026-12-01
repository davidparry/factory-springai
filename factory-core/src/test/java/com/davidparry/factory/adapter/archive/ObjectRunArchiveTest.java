package com.davidparry.factory.adapter.archive;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObjectRunArchiveTest {

    private final Map<String, String> objects = new HashMap<>();

    private final ObjectStore store = new ObjectStore() {

        @Override
        public void put(String bucket, String key, String body) {
            ObjectRunArchiveTest.this.objects.put(bucket + "/" + key, body);
        }

        @Override
        public Optional<String> get(String bucket, String key) {
            return Optional.ofNullable(ObjectRunArchiveTest.this.objects.get(bucket + "/" + key));
        }
    };

    private final ObjectRunArchive archive = new ObjectRunArchive(this.store, "factory-runs");

    @Test
    void aSnapshotIsStoredUnderItsWorkInTheArchiveBucket() {
        this.archive.store(new WorkId("REQ-1"), "{\"entries\":[]}");

        assertThat(this.objects).containsExactly(Map.entry("factory-runs/REQ-1", "{\"entries\":[]}"));
        assertThat(this.archive.read(new WorkId("REQ-1"))).contains("{\"entries\":[]}");
    }

    @Test
    void aMissingBodyIsStoredEmpty() {
        this.archive.store(new WorkId("REQ-1"), null);

        assertThat(this.archive.read(new WorkId("REQ-1"))).contains("");
    }

    @Test
    void aWorkNeverArchivedReadsEmpty() {
        assertThat(this.archive.read(new WorkId("REQ-2"))).isEmpty();
    }

    @Test
    void anArchiveNeedsABucket() {
        assertThatThrownBy(() -> new ObjectRunArchive(this.store, " ")).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("An archive needs a bucket");
        assertThatThrownBy(() -> new ObjectRunArchive(this.store, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
