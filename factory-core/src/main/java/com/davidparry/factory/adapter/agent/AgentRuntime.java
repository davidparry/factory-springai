package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.longterm.LongTermMemory;

/**
 * What every agent's calls share besides the agent's spec and models: the context settings, the
 * observer that watches each call, long-term memory, and the {@code router} that orders an agent's
 * models and decides when a call moves to the next one.
 */
public record AgentRuntime(ContextSettings settings, AgentObserver observer, LongTermMemory longTerm,
        ModelRouter router) {

    public AgentRuntime {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(observer, "observer");
        Objects.requireNonNull(longTerm, "longTerm");
        Objects.requireNonNull(router, "router");
    }
}
