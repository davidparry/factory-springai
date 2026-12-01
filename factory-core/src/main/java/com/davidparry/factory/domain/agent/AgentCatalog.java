package com.davidparry.factory.domain.agent;

import java.util.Set;

/**
 * Looks up a typed agent by id. The catalog is how orchestration asks for a task without knowing
 * how that task is wired.
 *
 * <p>Callers that always need one agent should inject that {@link Agent} directly; this type is the
 * lookup for code that has an {@link AgentId} at runtime.
 */
public interface AgentCatalog {

    /** The agent registered as {@code id}, failing when there is none or its types differ. */
    <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType);

    /** The ids of every registered agent. */
    Set<AgentId> registered();
}
