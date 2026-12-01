package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ContextCandidate;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelectionRequest;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Asks the {@code memory-selector} agent, on the decision model, which of the entries that overflow
 * another agent's budget go into that agent's prompt.
 *
 * <p>Any failure, and any choice that names an entry it was not offered, does not fit or is not
 * confident enough, comes back as "no opinion", so the planner's deterministic fill decides.
 */
public final class AgentMemorySelector implements MemorySelector {

    private static final Logger log = LoggerFactory.getLogger(AgentMemorySelector.class);

    private final Agent<MemorySelectionRequest, ContextSelection> selector;

    public AgentMemorySelector(Agent<MemorySelectionRequest, ContextSelection> selector) {
        this.selector = Objects.requireNonNull(selector, "selector");
    }

    @Override
    public Optional<ContextSelection> select(AgentId agent, String task, List<ContextCandidate> candidates, int room) {
        ContextSelection selection;
        try {
            selection = this.selector.run(new MemorySelectionRequest(agent, task, candidates, room), throwaway());
        }
        catch (RuntimeException ex) {
            log.warn("Memory selection for agent {} failed ({}); the newest entries are used instead", agent,
                    ex.getClass().getSimpleName());
            return Optional.empty();
        }
        Map<String, ContextCandidate> offered = candidates.stream()
                .collect(Collectors.toMap(ContextCandidate::id, Function.identity(), (a, b) -> a));
        if (selection == null || !selection.acceptableFor(offered, room)) {
            log.info("Memory selection for agent {} was not used: it named unknown entries, did not fit or was not confident enough",
                    agent);
            return Optional.empty();
        }
        return Optional.of(selection);
    }

    /** Its own work, so nothing the selector writes reaches the board of the agent it chooses for. */
    private static AgentSession throwaway() {
        return new AgentSession(new WorkId("ephemeral-" + UUID.randomUUID()));
    }
}
