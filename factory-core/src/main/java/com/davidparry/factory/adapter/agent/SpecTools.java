package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.springframework.ai.tool.ToolCallback;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Spec catalog tools for one catalog pass. Empty until that work's repositories are checked out.
 * Other agents are not given them.
 */
interface SpecTools {

    List<ToolCallback> forAgent(AgentId agent, WorkId work);

    SpecTools NONE = (agent, work) -> List.of();
}
