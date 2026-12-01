package com.davidparry.factory.domain.memory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;

import static org.assertj.core.api.Assertions.assertThat;

class BoardCompactorTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-01T00:00:00Z"), ZoneOffset.UTC);

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(CLOCK);

    @Test
    void withNoSlicesToCompactTheBoardIsLeftAlone() {
        post("Q: a? A: 1");
        post("Q: b? A: 2");
        new BoardCompactor(this.memory, text -> 1000, CompactSettings.disabled()).compact(WORK);
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).hasSize(2);
        assertThat(this.memory.head(WORK)).as("nothing hidden, nothing appended").isEqualTo(2);
    }

    @Test
    void aSliceUnderTheCapIsLeftAlone() {
        post("Q: a? A: 1");
        BoardCompactor compactor = new BoardCompactor(this.memory, String::length,
                new CompactSettings(List.of(MemoryId.PRIOR_QA), 100, 50));

        compactor.compact(WORK);

        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).hasSize(1);
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA).getFirst().type()).isEqualTo("String");
    }

    @Test
    void overflowingPriorQaKeepsTheNewestAndAppendsASummaryOfWhatWasHidden() {
        post("Q: question 1? A: " + "old ".repeat(20));
        post("Q: question 2? A: " + "mid ".repeat(20));
        post("Q: question 3? A: " + "new ".repeat(20));
        BoardCompactor compactor = new BoardCompactor(this.memory, String::length,
                new CompactSettings(List.of(MemoryId.PRIOR_QA), 80, 40));

        compactor.compact(WORK);

        List<MemoryEntry> visible = this.memory.visible(WORK, MemoryId.PRIOR_QA);
        assertThat(visible.getLast().type()).isEqualTo(BoardCompactor.SUMMARY_TYPE);
        assertThat(visible.getLast().payload()).startsWith("Compacted ");
        assertThat(visible.getLast().producer()).isEqualTo(BoardCompactor.PRODUCER);
        assertThat(visible.stream().filter(entry -> !BoardCompactor.SUMMARY_TYPE.equals(entry.type())))
                .extracting(MemoryEntry::payload)
                .allMatch(payload -> payload.contains("question 3"));
        assertThat(this.memory.history(WORK).stream().filter(MemoryEntry::hidden))
                .extracting(MemoryEntry::payload)
                .anyMatch(payload -> payload.contains("question 1"));
    }

    @Test
    void attemptsAreNeverCompacted() {
        this.memory.append(WORK, 0, Producer.agent("readiness"),
                List.of(new NewEntry(MemoryId.ATTEMPTS, "StepAttempt", "attempt-record")));
        BoardCompactor compactor = new BoardCompactor(this.memory, String::length,
                CompactSettings.defaults());

        compactor.compact(WORK);

        assertThat(this.memory.visible(WORK, MemoryId.ATTEMPTS)).hasSize(1);
        assertThat(this.memory.visible(WORK, MemoryId.ATTEMPTS).getFirst().hidden()).isFalse();
    }

    private void post(String payload) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", payload)));
    }
}
