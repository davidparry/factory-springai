package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Memory jobs kept on the boards: a run's end writes its {@link MemoryJob} in the same append as the
 * final status, and the job is done later, off the pass, by whoever drains these jobs.
 * {@link MemoryStore} cannot list works, so the index is a board of its own, {@link #WORK}: one
 * {@link MemoryId#MEMORY_JOBS} entry per run end, naming the work. It is written before the job, so
 * no job is written that the index does not name, and hidden once its work holds no job that is not
 * done, including when the end it announced was never written. Each index write passes the head it
 * read and is tried again on a {@link MemoryConflictException}, so processes that share a store keep
 * one index.
 */
public final class BoardMemoryJobs implements MemoryJobs {

    /** The work the index is kept on. It is not a run. */
    public static final WorkId WORK = new WorkId("factory-memory-jobs");

    static final Producer PRODUCER = Producer.source("memory-jobs");

    static final int TRIES = 5;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final Clock clock;

    public BoardMemoryJobs(MemoryStore memory, MemoryCodec codec, Clock clock) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Whether {@code work} is the index rather than a run. */
    public static boolean reserved(WorkId work) {
        return WORK.equals(Objects.requireNonNull(work, "work"));
    }

    @Override
    public void recordEnd(RunBoard board, RunState state, List<ContextId> publishTo) {
        MemoryJob job = new MemoryJob(state.status(), publishTo.stream().map(ContextId::value).toList(),
                state.updatedAtMillis());
        retried(() -> this.memory.append(WORK, this.memory.head(WORK), PRODUCER,
                List.of(new NewEntry(MemoryId.MEMORY_JOBS, "String", board.work().value()))));
        board.record(state, job);
    }

    /** The index, oldest first: one entry per run end whose work may still hold a job that is not done. */
    public List<Indexed> indexed() {
        return this.memory.visible(WORK, MemoryId.MEMORY_JOBS).stream()
                .map(entry -> new Indexed(entry.sequence(), new WorkId(entry.payload())))
                .toList();
    }

    /** The jobs on {@code work}'s board that are not marked done, oldest first. */
    public List<Pending> pending(WorkId work) {
        String jobType = this.codec.typeOf(MemoryJob.class);
        String doneType = this.codec.typeOf(MemoryJobDone.class);
        List<MemoryEntry> entries = this.memory.visible(work, MemoryId.MEMORY_JOBS);
        Set<Long> done = new HashSet<>();
        for (MemoryEntry entry : entries) {
            if (entry.type().equals(doneType)) {
                done.add(this.codec.decode(entry, MemoryJobDone.class).job());
            }
        }
        return entries.stream()
                .filter(entry -> entry.type().equals(jobType) && !done.contains(entry.sequence()))
                .map(entry -> new Pending(entry.sequence(), this.codec.decode(entry, MemoryJob.class)))
                .toList();
    }

    /**
     * Marks the job at sequence {@code job} of {@code work}'s board done, or given up when
     * {@code failure} says why.
     */
    public void done(WorkId work, long job, String failure) {
        new RunBoard(this.memory, this.codec, work).appendAtHead(PRODUCER,
                List.of(this.codec.entry(MemoryId.MEMORY_JOBS, new MemoryJobDone(job, failure, this.clock.millis()))));
    }

    /** Hides the index entry {@code indexed}; hiding it again changes nothing. */
    public void clear(Indexed indexed) {
        retried(() -> this.memory.hide(WORK, this.memory.head(WORK), indexed.sequence()));
    }

    private static void retried(Runnable write) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            try {
                write.run();
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /** One index entry: a run end of {@code work}, at {@code sequence} of the index. */
    public record Indexed(long sequence, WorkId work) {
    }

    /** A job not yet done: the job, at {@code sequence} of its run's board. */
    public record Pending(long sequence, MemoryJob job) {
    }
}
