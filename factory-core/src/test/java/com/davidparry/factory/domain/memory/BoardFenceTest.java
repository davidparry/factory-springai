package com.davidparry.factory.domain.memory;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class BoardFenceTest {

    private static final WorkId OUTER = new WorkId("REQ-1");

    private static final WorkId INNER = new WorkId("REQ-2");

    private static final WorkId UNRELATED = new WorkId("REQ-3");

    private static final Producer WRITER = Producer.source("test");

    private static final List<NewEntry> DECISION = List.of(new NewEntry(MemoryId.DECISIONS, "Decision", "approved"));

    @Test
    void aDifferentNestedFenceStillEnforcesTheOuterWorksOwner() {
        MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        MemoryStore fencedWrites = BoardFence.writes(memory);
        publish(memory, OUTER, "outer");
        publish(memory, INNER, "inner");

        new BoardFence(OUTER, "outer").during(() -> {
            new BoardFence(INNER, "inner").during(() -> {
                assertThat(BoardFence.active(OUTER)).isTrue();
                assertThat(BoardFence.active(INNER)).isTrue();
                assertThat(BoardFence.active(UNRELATED)).isFalse();
                fencedWrites.append(OUTER, memory.head(OUTER), WRITER, DECISION);

                publish(memory, OUTER, "successor");
                long takeoverHead = memory.head(OUTER);
                assertThatExceptionOfType(BoardFence.Lost.class)
                        .isThrownBy(() -> fencedWrites.append(OUTER, takeoverHead, WRITER, DECISION))
                        .withMessage("The pass no longer owns work REQ-1");
                assertThat(memory.head(OUTER)).isEqualTo(takeoverHead);
                assertThat(memory.latest(OUTER, BoardFence.OWNER)).get()
                        .extracting(MemoryEntry::payload).isEqualTo("successor");

                fencedWrites.append(INNER, memory.head(INNER), WRITER, DECISION);
                fencedWrites.append(UNRELATED, memory.head(UNRELATED), WRITER, DECISION);
                return null;
            });
            assertThat(BoardFence.active(INNER)).isFalse();
            assertThat(BoardFence.active(OUTER)).isTrue();
            return null;
        });

        assertThat(BoardFence.active(OUTER)).isFalse();
        for (WorkId work : List.of(OUTER, INNER, UNRELATED)) {
            assertThat(memory.visible(work, MemoryId.DECISIONS)).extracting(MemoryEntry::payload)
                    .containsExactly("approved");
        }
    }

    private static void publish(MemoryStore memory, WorkId work, String token) {
        memory.append(work, memory.head(work), WRITER, List.of(new NewEntry(BoardFence.OWNER, BoardFence.TYPE, token)));
    }
}
