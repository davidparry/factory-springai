package com.davidparry.factory.adapter.graph;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.agent.ResumeState;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.checkpoint.CheckpointStore;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Keeps each run's checkpoint on its work's board, in the {@link MemoryId#CHECKPOINTS} slice, so the
 * board stays the run's record and a run resumes on whichever process reads it next. A run's id is
 * its work's id. Saving appends the snapshot, and the newest wins. Deleting hides every snapshot the
 * run has, so a run driven again starts from scratch.
 *
 * <p>A snapshot over {@link #MAX_SNAPSHOT_BYTES} is refused, and the refusal names the work and the
 * size, not the snapshot: that is {@link MemoryStore#MAX_PAYLOAD_BYTES}, the most every board backend
 * holds in one entry. A write that finds the board moved is made again at the new head, since a
 * snapshot does not depend on the board's other entries. Every attempt rechecks the pass fence
 * against that same board's head, so retries cannot publish a displaced pass's snapshot.
 */
public final class BoardCheckpointStore implements CheckpointStore {

    /** The most bytes of JSON one snapshot may take. */
    public static final int MAX_SNAPSHOT_BYTES = MemoryStore.MAX_PAYLOAD_BYTES;

    public static final Producer PRODUCER = Producer.source("checkpoints");

    static final String TYPE = "ResumeState";

    static final int TRIES = 5;

    private final MemoryStore memory;

    private final JsonMapper json = JsonMapper.builder().build();

    public BoardCheckpointStore(MemoryStore memory) {
        this.memory = Objects.requireNonNull(memory, "memory");
    }

    @Override
    public void save(RunIdentification runId, ResumeState snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        WorkId work = work(runId);
        String payload = this.json.writerFor(ResumeState.class).writeValueAsString(snapshot);
        int bytes = payload.getBytes(StandardCharsets.UTF_8).length;
        if (bytes > MAX_SNAPSHOT_BYTES) {
            throw new IllegalStateException("The checkpoint of %s takes %d KB, but a board entry holds at most %d KB"
                    .formatted(work.value(), kilobytes(bytes), kilobytes(MAX_SNAPSHOT_BYTES)));
        }
        List<NewEntry> entry = List.of(new NewEntry(MemoryId.CHECKPOINTS, TYPE, payload));
        retried(() -> BoardFence.append(this.memory, work, this.memory.head(work), PRODUCER, entry));
    }

    @Override
    public @Nullable ResumeState getLatestSnapshot(RunIdentification runId) {
        return this.memory.latest(work(runId), MemoryId.CHECKPOINTS)
                .filter(entry -> entry.type().equals(TYPE))
                .map(entry -> this.json.readValue(entry.payload(), ResumeState.class))
                .orElse(null);
    }

    @Override
    public void delete(RunIdentification runId) {
        WorkId work = work(runId);
        BoardFence.check(this.memory, work);
        for (MemoryEntry entry : this.memory.visible(work, MemoryId.CHECKPOINTS)) {
            retried(() -> BoardFence.hide(this.memory, work, this.memory.head(work), entry.sequence()));
        }
    }

    private static WorkId work(RunIdentification runId) {
        return new WorkId(Objects.requireNonNull(runId, "runId").runId());
    }

    private static long kilobytes(int bytes) {
        return (bytes + 1023) / 1024;
    }

    private static <T> T retried(Supplier<T> write) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            try {
                return write.get();
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }
}
