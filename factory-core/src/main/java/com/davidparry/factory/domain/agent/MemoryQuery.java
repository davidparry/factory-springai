package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * What one call asks of the memory sources: the agent's spec, for its reads, long-term reference,
 * episodes, contract and profile; the task; and the board and contexts the call reads.
 *
 * @param head the board sequence the call reads at, where the agent's write is made
 * @param contexts the contexts the work runs in, whose memory the agent may see
 * @param board the work's board as a prompt reads it
 * @param estimator counts tokens for the model the call is planned for
 */
public record MemoryQuery(AgentSpec<?, ?> spec, String task, WorkId work, long head, List<ContextId> contexts,
        SessionView board, TokenEstimator estimator) {

    public MemoryQuery {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(work, "work");
        if (head < 0) {
            throw new IllegalArgumentException("A board head is a sequence, not " + head);
        }
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(estimator, "estimator");
    }

    /** The revision of the profile the agent was composed with, or {@code null} when the profile has no rules. */
    public String profileRevision() {
        CompiledProfile profile = this.spec.profile();
        return profile.rules().isEmpty() ? null : profile.revision();
    }
}
