package com.davidparry.factory.domain.memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryListenerTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    @Test
    void aListenerHearsOnlyWhatItOverrides() {
        List<String> heard = new ArrayList<>();
        MemoryListener appendsOnly = new MemoryListener() {

            @Override
            public void onAppended(List<MemoryEntry> entries) {
                heard.add("appended");
            }
        };
        MemoryListener hidesOnly = new MemoryListener() {

            @Override
            public void onHidden(MemoryEntry entry) {
                heard.add("hidden");
            }
        };
        MemoryEntry entry = new MemoryEntry(WORK, 1, MemoryId.DECISIONS, "Verdict", "READY", Producer.human(),
                Instant.EPOCH, false);

        appendsOnly.onHidden(entry);
        appendsOnly.onConflict(new MemoryConflictException(WORK, 0, 1, Producer.human()));
        hidesOnly.onAppended(List.of(entry));

        assertThat(heard).isEmpty();
    }
}
