package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.springframework.ai.tool.ToolCallback;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Spec tools for one pass: the requirement and spec tools of the spec server rooted at each of
 * the work's checkouts. Empty until that work's repositories are checked out, and empty for an
 * agent that does not work from the requirements. The catalog and design agents can read and
 * write the requirements and specs through the server with them, but are not made to.
 */
interface SpecTools {

    List<ToolCallback> forAgent(AgentId agent, WorkId work);

    SpecTools NONE = (agent, work) -> List.of();
}
