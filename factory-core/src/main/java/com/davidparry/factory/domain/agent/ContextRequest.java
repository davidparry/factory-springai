package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.model.ContextBudget;

/**
 * Everything the {@link ContextPlanner} needs to build one prompt: the task, the memory candidates
 * the {@link MemoryComposer} gathered, the model's context budget, and what an earlier attempt chose
 * and why it failed.
 *
 * @param candidates the memories competing for room, in the order they were gathered
 * @param boardTools whether the agent can fetch omitted entries with the board tools
 * @param prior the selection an earlier attempt of the same step used, or {@code null}
 * @param priorFingerprint the fingerprint that selection was made for
 * @param retryNote one line on why the previous attempt failed, placed after the task; or {@code null}
 * @param profileRevision the revision of the agent's profile, or {@code null} when it has no rules
 * @param sessionGeneration the board sequence of the newest session projection read, 0 when none was
 */
public record ContextRequest(AgentId agent, String task, List<ContextCandidate> candidates, ContextBudget budget,
        boolean boardTools, ContextSelection prior, String priorFingerprint, String retryNote, String profileRevision,
        long sessionGeneration) {

    static final String RETRY_HEADING = "\n\n## Previous attempt\n";

    public ContextRequest {
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(task, "task");
        candidates = candidates == null ? List.of() : List.copyOf(candidates);
        Objects.requireNonNull(budget, "budget");
        retryNote = retryNote == null || retryNote.isBlank() ? null : retryNote.strip();
        if (sessionGeneration < 0) {
            throw new IllegalArgumentException("A session generation is a board sequence, not " + sessionGeneration);
        }
    }

    /** A request with no board tools, no earlier attempt, no profile and no projection. */
    public static ContextRequest of(AgentId agent, String task, List<ContextCandidate> candidates,
            ContextBudget budget) {
        return new ContextRequest(agent, task, candidates, budget, false, null, null, null, null, 0);
    }

    /** These candidates, read at {@code sessionGeneration} for an agent with profile {@code profileRevision}. */
    public ContextRequest withMemory(List<ContextCandidate> candidates, String profileRevision,
            long sessionGeneration) {
        return new ContextRequest(this.agent, this.task, candidates, this.budget, this.boardTools, this.prior,
                this.priorFingerprint, this.retryNote, profileRevision, sessionGeneration);
    }

    public ContextRequest withBoardTools(boolean boardTools) {
        return new ContextRequest(this.agent, this.task, this.candidates, this.budget, boardTools, this.prior,
                this.priorFingerprint, this.retryNote, this.profileRevision, this.sessionGeneration);
    }

    public ContextRequest withPrior(ContextSelection prior, String fingerprint) {
        return new ContextRequest(this.agent, this.task, this.candidates, this.budget, this.boardTools, prior,
                fingerprint, this.retryNote, this.profileRevision, this.sessionGeneration);
    }

    public ContextRequest withRetryNote(String note) {
        return new ContextRequest(this.agent, this.task, this.candidates, this.budget, this.boardTools, this.prior,
                this.priorFingerprint, note, this.profileRevision, this.sessionGeneration);
    }

    /** What closes the prompt: the task, then the retry note if there is one. */
    public String closing() {
        return this.retryNote == null ? this.task : this.task + RETRY_HEADING + this.retryNote;
    }
}
