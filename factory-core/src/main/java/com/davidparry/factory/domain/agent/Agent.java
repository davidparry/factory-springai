package com.davidparry.factory.domain.agent;

/**
 * Connector for one highly specific task: typed input in, typed output out. The run coordinator
 * looks up each step's agent in the {@link AgentCatalog}.
 *
 * <p>The pack on disk, a directory under {@code agents/}, is policy: model role, prompt, skills,
 * tools, memories. An agent is the runtime: it prepares input, draws those memories, calls the
 * model, parses the result, applies the output guard, and writes gated memories.
 */
public interface Agent<I, O> {

    /** The id the agent is registered under, which its pack and its binding share. */
    AgentId id();

    /** The type {@link #run} takes; the catalog checks it on lookup. */
    Class<I> inputType();

    /** The type {@link #run} returns; the catalog checks it on lookup. */
    Class<O> outputType();

    /**
     * Runs the task on {@code input} for the session's work, writes the gated memories and returns
     * the verified output.
     */
    O run(I input, AgentSession session);
}
