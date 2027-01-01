package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.graph.NodeResumeState;
import org.springframework.ai.chat.metadata.DefaultUsage;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

class BoardCheckpointStoreTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final RunIdentification RUN = new RunIdentification("work-1", "work-1");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(
            Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void aSnapshotIsKeptOnTheWorksBoardAndTheNewestIsReadBack() {
        BoardCheckpointStore store = new BoardCheckpointStore(this.memory);

        store.save(RUN, snapshot("readiness"));
        store.save(RUN, snapshot("design.components"));

        assertThat(store.getLatestSnapshot(RUN).getName()).isEqualTo("design.components");
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).extracting(MemoryEntry::type, MemoryEntry::producer)
                .containsOnly(tuple("ResumeState", BoardCheckpointStore.PRODUCER));
    }

    @Test
    void aRunWithNoCheckpointOrOnlyOtherEntriesHasNoSnapshot() {
        BoardCheckpointStore store = new BoardCheckpointStore(this.memory);
        this.memory.append(WORK, 0, Producer.source("someone"),
                List.of(new NewEntry(MemoryId.CHECKPOINTS, "SomethingElse", "{}")));

        assertThat(store.getLatestSnapshot(RUN)).isNull();
        assertThat(store.getLatestSnapshot(new RunIdentification("work-2", "work-2"))).isNull();
    }

    @Test
    void deletingHidesEveryCheckpoint() {
        BoardCheckpointStore store = new BoardCheckpointStore(this.memory);
        store.save(RUN, snapshot("readiness"));
        store.save(RUN, snapshot("design.components"));

        store.delete(RUN);

        assertThat(store.getLatestSnapshot(RUN)).isNull();
        assertThat(this.memory.history(WORK)).hasSize(2).allMatch(MemoryEntry::hidden);
    }

    @Test
    void aSnapshotOverTheLimitIsRefusedNamingTheWorkAndTheSizeButNotTheContent() {
        BoardCheckpointStore store = new BoardCheckpointStore(this.memory);
        NodeResumeState tooLarge = NodeResumeState.forLeaf("design.risks",
                tree(Map.of("work", "SECRET".repeat(BoardCheckpointStore.MAX_SNAPSHOT_BYTES / 6 + 1))), List.of(),
                Map.of(), new DefaultUsage(0, 0), tree(Map.of()));

        assertThatIllegalStateException().isThrownBy(() -> store.save(RUN, tooLarge))
                .withMessageStartingWith("The checkpoint of work-1 takes 351 KB")
                .withMessageEndingWith("a board entry holds at most 350 KB")
                .withMessageNotContaining("SECRET");
        assertThat(this.memory.head(WORK)).isZero();
    }

    @Test
    void aSaveThatFindsTheBoardMovedIsMadeAgainAtTheNewHead() {
        BoardCheckpointStore store = new BoardCheckpointStore(new Racing(this.memory, 2));

        store.save(RUN, snapshot("readiness"));

        assertThat(this.memory.head(WORK)).isEqualTo(3);
        assertThat(store.getLatestSnapshot(RUN).getName()).isEqualTo("readiness");
    }

    @Test
    void aDeleteThatFindsTheBoardMovedHidesAtTheNewHead() {
        new BoardCheckpointStore(this.memory).save(RUN, snapshot("readiness"));
        BoardCheckpointStore store = new BoardCheckpointStore(new Racing(this.memory, 1));

        store.delete(RUN);

        assertThat(store.getLatestSnapshot(RUN)).isNull();
        assertThat(this.memory.visible(WORK, MemoryId.DECISIONS)).hasSize(1);
    }

    @Test
    void aTakeoverBetweenTheFenceCheckAndAppendCannotPublishAStaleSnapshot() {
        owner(WORK, "old");
        BoardCheckpointStore current = new BoardCheckpointStore(this.memory);
        BoardCheckpointStore displaced = new BoardCheckpointStore(new Racing(this.memory, 1, work -> {
            owner(work, "next");
            new BoardFence(work, "next").during(() -> {
                current.save(RUN, snapshot("next"));
                return null;
            });
        }));

        assertThatExceptionOfType(BoardFence.Lost.class)
                .isThrownBy(() -> new BoardFence(WORK, "old").during(() -> {
                    displaced.save(RUN, snapshot("stale"));
                    return null;
                }));

        assertThat(current.getLatestSnapshot(RUN).getName()).isEqualTo("next");
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).hasSize(1);
    }

    @Test
    void aTakeoverBetweenTheFenceCheckAndHideCannotDeleteCheckpoints() {
        owner(WORK, "old");
        BoardCheckpointStore current = new BoardCheckpointStore(this.memory);
        current.save(RUN, snapshot("keep"));
        BoardCheckpointStore displaced = new BoardCheckpointStore(new Racing(this.memory, 1,
                work -> owner(work, "next")));

        assertThatExceptionOfType(BoardFence.Lost.class)
                .isThrownBy(() -> new BoardFence(WORK, "old").during(() -> {
                    displaced.delete(RUN);
                    return null;
                }));

        assertThat(current.getLatestSnapshot(RUN).getName()).isEqualTo("keep");
    }

    @Test
    void aBoardThatKeepsMovingFailsTheSaveAfterItsTries() {
        BoardCheckpointStore store = new BoardCheckpointStore(new Racing(this.memory, Integer.MAX_VALUE));

        assertThatExceptionOfType(MemoryConflictException.class).isThrownBy(() -> store.save(RUN, snapshot("x")));
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).isEmpty();
        assertThat(this.memory.head(WORK)).isEqualTo(BoardCheckpointStore.TRIES);
    }

    @Test
    void needsAStoreARunAndASnapshot() {
        BoardCheckpointStore store = new BoardCheckpointStore(this.memory);

        assertThatNullPointerException().isThrownBy(() -> new BoardCheckpointStore(null)).withMessage("memory");
        assertThatNullPointerException().isThrownBy(() -> store.save(RUN, null)).withMessage("snapshot");
        assertThatNullPointerException().isThrownBy(() -> store.getLatestSnapshot(null)).withMessage("runId");
    }

    private static NodeResumeState snapshot(String node) {
        return NodeResumeState.forLeaf(node, tree(Map.of("work", WORK.value())), List.of(), Map.of(),
                new DefaultUsage(1, 2), tree(Map.of("work", Map.of("value", WORK.value()))));
    }

    private static JsonNode tree(Object value) {
        return JSON.valueToTree(value);
    }

    private void owner(WorkId work, String token) {
        this.memory.append(work, this.memory.head(work), Producer.source("test-lock"),
                List.of(new NewEntry(BoardFence.OWNER, BoardFence.TYPE, token)));
    }

    /** A board another writer moves just before each of the first {@code races} writes made through it. */
    private static final class Racing implements MemoryStore {

        private final MemoryStore board;

        private final Consumer<WorkId> move;

        private int races;

        Racing(MemoryStore board, int races) {
            this(board, races, work -> board.append(work, board.head(work), Producer.source("other"),
                    List.of(new NewEntry(MemoryId.DECISIONS, "String", "moved"))));
        }

        Racing(MemoryStore board, int races, Consumer<WorkId> move) {
            this.board = board;
            this.races = races;
            this.move = move;
        }

        @Override
        public long head(WorkId work) {
            return this.board.head(work);
        }

        @Override
        public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
            race(work);
            return this.board.append(work, expectedHead, producer, entries);
        }

        @Override
        public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
            race(work);
            return this.board.hide(work, expectedHead, sequence);
        }

        @Override
        public List<MemoryEntry> history(WorkId work) {
            return this.board.history(work);
        }

        private void race(WorkId work) {
            if (this.races > 0) {
                this.races--;
                this.move.accept(work);
            }
        }
    }
}
