package com.davidparry.factory.adapter.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;

/**
 * In-process {@link AgentCatalog} of composed agents: the run coordinator takes each step's agent
 * from it, and {@code require} hands an agent out only for the input and output types it was built
 * with. Duplicate ids fail at construction so a mis-registered spec cannot silently replace another
 * task.
 */
public final class DefaultAgentCatalog implements AgentCatalog {

    private final Map<AgentId, Agent<?, ?>> agents;

    public DefaultAgentCatalog(List<Agent<?, ?>> agents) {
        Map<AgentId, Agent<?, ?>> map = new LinkedHashMap<>();
        for (Agent<?, ?> agent : agents) {
            Agent<?, ?> previous = map.put(agent.id(), agent);
            if (previous != null) {
                throw new IllegalStateException("Duplicate agent id '%s'".formatted(agent.id()));
            }
        }
        this.agents = Map.copyOf(map);
    }

    @Override
    public <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType) {
        Agent<?, ?> agent = this.agents.get(id);
        if (agent == null) {
            throw new IllegalStateException(
                    "No agent registered as '%s'; registered agents are %s".formatted(id, registered()));
        }
        if (!agent.inputType().equals(inputType) || !agent.outputType().equals(outputType)) {
            throw new IllegalStateException("Agent '%s' is %s -> %s, not %s -> %s".formatted(id,
                    agent.inputType().getName(), agent.outputType().getName(), inputType.getName(),
                    outputType.getName()));
        }
        @SuppressWarnings("unchecked")
        Agent<I, O> typed = (Agent<I, O>) agent;
        return typed;
    }

    @Override
    public Set<AgentId> registered() {
        return this.agents.keySet();
    }
}
