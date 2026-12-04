package com.davidparry.factory.contract;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.ResumeState;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.graph.NodeResumeState;
import org.springframework.ai.chat.metadata.DefaultUsage;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.graph.BoardCheckpointStore;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * What a run's checkpoints need from every {@link MemoryStore} adapter. A {@link BoardCheckpointStore}
 * on the store reads back the newest snapshot of a run as it was saved, starts the run from scratch
 * once its checkpoint is deleted, keeps each run's checkpoint apart, and holds the largest snapshot
 * it takes. That one, {@link BoardCheckpointStore#MAX_SNAPSHOT_BYTES}, fits in a DynamoDB item, at
 * most 400 KB, and in a Cosmos DB document, at most 2 MB, so each backend's test of this contract
 * stores it there. Each memory backend's test extends this class and supplies an empty store through
 * {@link #newStore}.
 */
public abstract class CheckpointStoreContract {

    protected static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");

    protected static final WorkId WORK = new WorkId("work-1");

    protected static final RunIdentification RUN = new RunIdentification(WORK.value(), WORK.value());

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private MemoryStore memory;

    private BoardCheckpointStore store;

    /** An empty store whose entries carry the time from {@code clock}. */
    protected abstract MemoryStore newStore(Clock clock);

    @BeforeEach
    void newBoard() {
        this.memory = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        this.store = new BoardCheckpointStore(this.memory);
    }

    @Test
    void aRunThatSavedNothingHasNoCheckpoint() {
        assertThat(this.store.getLatestSnapshot(RUN)).isNull();
    }

    @Test
    void theNewestSnapshotIsTheOneTheRunResumesFrom() {
        this.store.save(RUN, snapshot("readiness", "first"));
        this.store.save(RUN, snapshot("design.components", "second"));

        assertThat(this.store.getLatestSnapshot(RUN)).isInstanceOfSatisfying(NodeResumeState.class, state -> {
            assertThat(state.getName()).isEqualTo("design.components");
            assertThat(state.getSerializedNodeOutput().get("work").asString()).isEqualTo("second");
        });
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).hasSize(2)
                .allSatisfy(entry -> assertThat(entry.producer()).isEqualTo(BoardCheckpointStore.PRODUCER));
    }

    @Test
    void aSnapshotReadsBackAsItWasSaved() {
        NodeResumeState saved = NodeResumeState.forLeaf("awaitAnswers", tree(Map.of("work", "work-1", "round", 2)),
                List.of(tree(Map.of("role", "user", "text", "Which regions?"))),
                Map.of("spring-ai-iteration", tree(4)), new DefaultUsage(12, 34),
                tree(Map.of("work", Map.of("value", "work-1"))));

        this.store.save(RUN, saved);

        ResumeState read = this.store.getLatestSnapshot(RUN);
        assertThat(read).isInstanceOf(NodeResumeState.class);
        assertThat(((NodeResumeState) read).getSerializedNodeOutput()).isEqualTo(saved.getSerializedNodeOutput());
        assertThat(read.getName()).isEqualTo("awaitAnswers");
        assertThat(read.hasChild()).isFalse();
        assertThat(read.getSerializedConversation()).isEqualTo(saved.getSerializedConversation());
        assertThat(read.getSerializedStorage()).isEqualTo(saved.getSerializedStorage());
        assertThat(read.getSerializedInputValue()).isEqualTo(saved.getSerializedInputValue());
        assertThat(read.getUsage()).isNotNull();
        assertThat(read.getUsage().getPromptTokens()).isEqualTo(12);
        assertThat(read.getUsage().getCompletionTokens()).isEqualTo(34);
    }

    @Test
    void aSubgraphsSnapshotKeepsItsChild() {
        ResumeState child = snapshot("draft", "inner");
        this.store.save(RUN, ResumeState.forNonLeaf("improve", List.of(), Map.of(), child, null, tree("input")));

        ResumeState read = this.store.getLatestSnapshot(RUN);

        assertThat(read.getName()).isEqualTo("improve");
        assertThat(read.getChild()).isInstanceOfSatisfying(NodeResumeState.class,
                inner -> assertThat(inner.getName()).isEqualTo("draft"));
    }

    @Test
    void aDeletedCheckpointStartsTheRunFromScratchAndLeavesTheRestOfTheBoard() {
        this.memory.append(WORK, 0, Producer.source("run-intake"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Bill customers monthly.")));
        this.store.save(RUN, snapshot("readiness", "first"));
        this.store.save(RUN, snapshot("design.components", "second"));

        this.store.delete(RUN);

        assertThat(this.store.getLatestSnapshot(RUN)).isNull();
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).isEmpty();
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).hasSize(1);
        assertThat(this.memory.history(WORK)).filteredOn(entry -> entry.slice().equals(MemoryId.CHECKPOINTS))
                .hasSize(2).allMatch(MemoryEntry::hidden);
    }

    @Test
    void deletingARunWithNoCheckpointWritesNothing() {
        this.store.delete(RUN);

        assertThat(this.memory.head(WORK)).isZero();
    }

    @Test
    void eachRunsCheckpointIsKeptApart() {
        RunIdentification other = new RunIdentification("work-2", "work-2");
        this.store.save(RUN, snapshot("readiness", "mine"));
        this.store.save(other, snapshot("traceability", "theirs"));

        this.store.delete(other);

        assertThat(this.store.getLatestSnapshot(RUN).getName()).isEqualTo("readiness");
        assertThat(this.store.getLatestSnapshot(other)).isNull();
    }

    @Test
    void theLargestSnapshotTheStoreTakesIsStored() {
        NodeResumeState largest = snapshotOf(BoardCheckpointStore.MAX_SNAPSHOT_BYTES, 'x');

        this.store.save(RUN, largest);

        assertThat(((NodeResumeState) this.store.getLatestSnapshot(RUN)).getSerializedNodeOutput())
                .isEqualTo(largest.getSerializedNodeOutput());
    }

    @Test
    void aSnapshotOverTheLimitIsRefusedWithoutItsContentAndWritesNothing() {
        NodeResumeState tooLarge = snapshotOf(BoardCheckpointStore.MAX_SNAPSHOT_BYTES + 1, 'S');

        assertThatIllegalStateException().isThrownBy(() -> this.store.save(RUN, tooLarge))
                .withMessageContaining("work-1")
                .withMessageContaining("at most 350 KB")
                .withMessageNotContaining("SSSS");
        assertThat(this.memory.head(WORK)).isZero();
    }

    /** The snapshot a completed node leaves, its output naming {@code work}. */
    protected static NodeResumeState snapshot(String node, String work) {
        return NodeResumeState.forLeaf(node, tree(Map.of("work", work)), List.of(), Map.of(), new DefaultUsage(0, 0),
                tree(Map.of("work", Map.of("value", WORK.value()))));
    }

    /** A snapshot whose JSON takes exactly {@code bytes}, padded with {@code fill}. */
    protected static NodeResumeState snapshotOf(int bytes, char fill) {
        int overhead = size(padded(""));
        return padded(String.valueOf(fill).repeat(bytes - overhead));
    }

    private static NodeResumeState padded(String padding) {
        return NodeResumeState.forLeaf("design.risks", tree(Map.of("work", padding)), List.of(), Map.of(),
                new DefaultUsage(0, 0), tree(Map.of("work", Map.of("value", WORK.value()))));
    }

    private static int size(ResumeState state) {
        return JSON.writerFor(ResumeState.class).writeValueAsBytes(state).length;
    }

    private static JsonNode tree(Object value) {
        return JSON.valueToTree(value);
    }
}
