package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;
import java.util.function.LongConsumer;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * An outbox for passing a human decision back to its run. The decision and its intent are one
 * append. Because the store cannot list works, an index entry must exist before that append.
 */
public final class ApprovalResumeJobs {

    // Inside the namespace intake already reserves for human-link bookkeeping; not a token hash.
    static final WorkId INDEX = HumanLinks.work("approval-resumes");

    static final MemoryId RESUMES = new MemoryId("approval-resumes");

    private static final Producer WRITER = Producer.source("approval-resumes");

    private final MemoryStore memory;

    private final MemoryCodec codec;

    public ApprovalResumeJobs(MemoryStore memory, MemoryCodec codec) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    void record(WorkId work, long head, HumanDecision decision) {
        Job job = new Job(work.value(), decision.request(), head);
        NewEntry intent = this.codec.entry(RESUMES, job);
        retried(indexHead -> {
            if (indexed().stream().noneMatch(entry -> entry.job().equals(job))) {
                this.memory.append(INDEX, indexHead, WRITER, List.of(intent));
            }
        });
        this.memory.append(work, head, Producer.human(),
                List.of(this.codec.entry(MemoryId.HUMAN_DECISIONS, decision), intent));
    }

    public List<Indexed> indexed() {
        return this.memory.visible(INDEX, RESUMES).stream()
                .map(entry -> new Indexed(entry.sequence(), this.codec.decode(entry, Job.class)))
                .toList();
    }

    /**
     * Rechecks the exact board append named by this entry. Read the head first: if the append can
     * still succeed, an empty intent read is not proof that the entry can be cleared.
     */
    public State state(Indexed entry) {
        Job job = entry.job();
        WorkId work = entry.work();
        if (awaitingAppend(entry)) {
            return State.UNCONFIRMED;
        }
        boolean committed = this.memory.visible(work, RESUMES).stream()
                .anyMatch(intent -> intent.sequence() == job.expectedHead() + 2
                        && job.equals(this.codec.decode(intent, Job.class)));
        return committed ? State.COMMITTED : State.SUPERSEDED;
    }

    /** Whether the reserved append can still succeed. */
    public boolean awaitingAppend(Indexed entry) {
        return this.memory.head(entry.work()) <= entry.job().expectedHead();
    }

    public void clear(Indexed entry) {
        retried(head -> this.memory.hide(INDEX, head, entry.sequence()));
    }

    private void retried(LongConsumer write) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            try {
                write.accept(this.memory.head(INDEX));
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /** The work and request, at the exact head where the desk will record a decision. */
    public record Job(String work, String request, long expectedHead) {
    }

    public record Indexed(long sequence, Job job) {

        public WorkId work() {
            return new WorkId(this.job.work());
        }
    }

    public enum State {
        UNCONFIRMED, COMMITTED, SUPERSEDED
    }
}
