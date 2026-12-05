package com.davidparry.factory.domain.memory;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MemoryEntryTest {

    private static final WorkId WORK = new WorkId("work-1");

    @Test
    void anEntryNeverPrintsItsPayload() {
        MemoryEntry entry = entry(1, "confidential requirement text");

        assertThat(entry.toString()).contains("work-1").contains("requirements").doesNotContain("confidential");
    }

    @Test
    void hidingKeepsEverythingButVisibility() {
        MemoryEntry entry = entry(1, "Must do X.");

        MemoryEntry hidden = entry.asHidden();

        assertThat(hidden.hidden()).isTrue();
        assertThat(hidden).usingRecursiveComparison().ignoringFields("hidden").isEqualTo(entry);
        assertThat(hidden.asHidden()).isSameAs(hidden);
    }

    @Test
    void sequencesStartAtOneAndEveryEntryHasAType() {
        assertThatIllegalArgumentException().isThrownBy(() -> entry(0, "x")).withMessageContaining("start at 1");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NewEntry(MemoryId.DECISIONS, " ", "x"))
                .withMessageContaining("type");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NewEntry(MemoryId.DECISIONS, null, "x"))
                .withMessageContaining("type");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new MemoryEntry(WORK, 1, MemoryId.DECISIONS, "", "x", Producer.human(),
                        Instant.EPOCH, false))
                .withMessageContaining("type");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new MemoryEntry(WORK, 1, MemoryId.DECISIONS, null, "x", Producer.human(),
                        Instant.EPOCH, false))
                .withMessageContaining("type");
    }

    @Test
    void aHumanProducerCarriesNoPersonalIdentifier() {
        assertThat(Producer.human()).hasToString("human:human");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Producer(Producer.Kind.HUMAN, "jane.doe@example.com"))
                .withMessageContaining("no identifier");
        assertThatIllegalArgumentException().isThrownBy(() -> Producer.source(" ")).withMessageContaining("name");
        assertThatIllegalArgumentException().isThrownBy(() -> Producer.source(null)).withMessageContaining("name");
        assertThat(Producer.agent(" readiness ")).hasToString("agent:readiness");
    }

    @Test
    void aConflictNamesTheBoardStateButNoContent() {
        MemoryConflictException conflict = new MemoryConflictException(WORK, 2, 5, Producer.agent("readiness"));

        assertThat(conflict).hasMessage("The board for work 'work-1' is at 5, not the expected 2; nothing was written");
        assertThat(conflict.work()).isEqualTo(WORK);
        assertThat(conflict.expectedHead()).isEqualTo(2);
        assertThat(conflict.actualHead()).isEqualTo(5);
        assertThat(new MemoryConflictException(WORK, 2, 5).producer()).isEmpty();
    }

    private static MemoryEntry entry(long sequence, String payload) {
        return new MemoryEntry(WORK, sequence, MemoryId.REQUIREMENTS, "String", payload,
                Producer.source("requirements-fetcher"), Instant.EPOCH, false);
    }
}
