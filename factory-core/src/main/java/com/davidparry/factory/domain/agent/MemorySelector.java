package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Optional;

/**
 * Chooses which overflowing memory goes into a prompt. Asked only when the eligible memory does
 * not fit; empty means "no opinion", and the planner falls back to its deterministic fill.
 */
@FunctionalInterface
public interface MemorySelector {

    /**
     * Chooses which of {@code candidates} go in within {@code room} tokens, or returns empty to leave
     * the choice to the deterministic fill.
     *
     * @param agent the agent whose prompt is being planned
     * @param task the agent's task input, so relevance can be judged
     * @param candidates the entries that did not all fit, in fallback order
     * @param room tokens the selection may use
     */
    Optional<ContextSelection> select(AgentId agent, String task, List<ContextCandidate> candidates, int room);

    /** A selector with no opinion, so the planner always uses its deterministic fill. */
    static MemorySelector none() {
        return (agent, task, candidates, room) -> Optional.empty();
    }
}
