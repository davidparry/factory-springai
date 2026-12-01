package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The work an agent run belongs to, so it can draw and write the memories named in its pack, the
 * token budget the run still has, the memory contexts long-term memory is read from, and, when a
 * step runner drives the call, the attempt being made.
 *
 * @param attempt the attempt at a step this call is, or {@code null} outside a run's steps
 * @param contexts the memory contexts the run draws on; long-term memory is read only from these
 */
public record AgentSession(WorkId workId, RunBudget budget, AttemptContext attempt, List<ContextId> contexts) {

    public AgentSession {
        Objects.requireNonNull(workId, "workId");
        budget = budget == null ? RunBudget.unlimited() : budget;
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
    }

    public AgentSession(WorkId workId) {
        this(workId, RunBudget.unlimited(), null, List.of());
    }

    public AgentSession(WorkId workId, RunBudget budget) {
        this(workId, budget, null, List.of());
    }

    public AgentSession withBudget(RunBudget budget) {
        return new AgentSession(this.workId, budget, this.attempt, this.contexts);
    }

    public AgentSession withAttempt(AttemptContext attempt) {
        return new AgentSession(this.workId, this.budget, attempt, this.contexts);
    }

    public AgentSession withContexts(List<ContextId> contexts) {
        return new AgentSession(this.workId, this.budget, this.attempt, contexts);
    }
}
