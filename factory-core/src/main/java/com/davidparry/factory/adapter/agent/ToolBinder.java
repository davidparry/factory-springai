package com.davidparry.factory.adapter.agent;

import java.util.List;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * Resolves the tool ids an agent's pack lists to the objects whose {@code @Tool} methods that agent
 * may call. The agent factory turns those methods into Spring AI callbacks.
 *
 * <p>Unknown ids fail here, at composition time, rather than as a surprise mid-request.
 */
public interface ToolBinder {

    /** The tool object for each id in {@code requested}, in the same order. */
    List<Object> bind(List<ToolId> requested);
}
