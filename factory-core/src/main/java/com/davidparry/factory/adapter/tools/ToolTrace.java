package com.davidparry.factory.adapter.tools;

/**
 * Hears each tool call a step's model makes: the arguments, what the tool returned, and what the
 * model was shown after the result cap. The text is for the replay, never the log.
 */
@FunctionalInterface
public interface ToolTrace {

    /** {@code agent} is the step's agent id, or {@code null} when the call carried none. */
    void called(String agent, String tool, String input, String raw, String shown);

    /** A trace that keeps nothing. */
    static ToolTrace none() {
        return (agent, tool, input, raw, shown) -> {
        };
    }
}
