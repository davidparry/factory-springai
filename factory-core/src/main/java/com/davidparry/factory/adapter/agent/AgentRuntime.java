package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.MemoryComposer;
import com.davidparry.factory.domain.run.PromptScreen;

/**
 * What every agent's calls share besides the agent's spec and models: the context settings, the
 * observer that watches each call, the {@code composer} that builds each call's memory pack, the
 * {@code router} that orders an agent's models and decides when a call moves to the next one, and
 * the {@code screen} that reads each tool's result before the model does.
 */
public record AgentRuntime(ContextSettings settings, AgentObserver observer, MemoryComposer composer,
        ModelRouter router, PromptScreen screen) {

    public AgentRuntime {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(observer, "observer");
        Objects.requireNonNull(composer, "composer");
        Objects.requireNonNull(router, "router");
        Objects.requireNonNull(screen, "screen");
    }

    /** A runtime whose screen looks only for instruction overrides from its fixed list. */
    public AgentRuntime(ContextSettings settings, AgentObserver observer, MemoryComposer composer,
            ModelRouter router) {
        this(settings, observer, composer, router, new PromptScreen());
    }
}
