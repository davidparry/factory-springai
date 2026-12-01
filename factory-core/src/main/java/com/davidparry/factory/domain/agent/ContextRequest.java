package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;

/**
 * Everything the {@link ContextPlanner} needs to build one prompt: the task, the memory reads and
 * the board they draw on, extra candidates, the model's context budget, and what an earlier attempt
 * chose and why it failed.
 *
 * @param extra candidates from outside the board, such as eager long-term memories
 * @param boardTools whether the agent can fetch omitted entries with the board tools
 * @param prior the selection an earlier attempt of the same step used, or {@code null}
 * @param priorFingerprint the fingerprint that selection was made for
 * @param retryNote one line on why the previous attempt failed, placed after the task; or {@code null}
 */
public record ContextRequest(AgentId agent, String task, List<MemoryRead> reads, MemoryStore memory, WorkId work,
        ContextBudget budget, List<ContextCandidate> extra, boolean boardTools, ContextSelection prior,
        String priorFingerprint, String retryNote) {

    static final String RETRY_HEADING = "\n\n## Previous attempt\n";

    public ContextRequest {
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(task, "task");
        reads = reads == null ? List.of() : List.copyOf(reads);
        Objects.requireNonNull(memory, "memory");
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(budget, "budget");
        extra = extra == null ? List.of() : List.copyOf(extra);
        retryNote = retryNote == null || retryNote.isBlank() ? null : retryNote.strip();
    }

    /** A request with no extra candidates, no board tools and no earlier attempt. */
    public static ContextRequest of(AgentId agent, String task, List<MemoryRead> reads, MemoryStore memory,
            WorkId work, ContextBudget budget) {
        return new ContextRequest(agent, task, reads, memory, work, budget, List.of(), false, null, null, null);
    }

    public ContextRequest withExtra(List<ContextCandidate> extra) {
        return new ContextRequest(this.agent, this.task, this.reads, this.memory, this.work, this.budget, extra,
                this.boardTools, this.prior, this.priorFingerprint, this.retryNote);
    }

    public ContextRequest withBoardTools(boolean boardTools) {
        return new ContextRequest(this.agent, this.task, this.reads, this.memory, this.work, this.budget, this.extra,
                boardTools, this.prior, this.priorFingerprint, this.retryNote);
    }

    public ContextRequest withPrior(ContextSelection prior, String fingerprint) {
        return new ContextRequest(this.agent, this.task, this.reads, this.memory, this.work, this.budget, this.extra,
                this.boardTools, prior, fingerprint, this.retryNote);
    }

    public ContextRequest withRetryNote(String note) {
        return new ContextRequest(this.agent, this.task, this.reads, this.memory, this.work, this.budget, this.extra,
                this.boardTools, this.prior, this.priorFingerprint, note);
    }

    /** What closes the prompt: the task, then the retry note if there is one. */
    public String closing() {
        return this.retryNote == null ? this.task : this.task + RETRY_HEADING + this.retryNote;
    }
}
