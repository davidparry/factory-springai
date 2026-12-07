package com.davidparry.factory.adapter.agent;

import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * Which tools of the spec harness MCP server the factory attaches. The server itself still exposes
 * every tool. The requirements chat, the readiness agent, gets the ones that write and check
 * {@code requirements/requirements.json}. The rest of that server, including the tools that run
 * tests and commands, stays off every agent. The local Git MCP server's tools, named in
 * {@link #GIT}, stay off every agent too. A tool from any other MCP server is left as it is.
 */
final class SpecMcpTools {

    /** The tools that record a requirement and check it against the catalog format. */
    static final Set<String> CATALOG = Set.of(
            "list_requirements",
            "get_requirement",
            "validate_spec",
            "refine_requirement",
            "requirement_create",
            "requirement_update",
            "requirement_delete",
            "requirement_ask",
            "requirement_decide",
            "requirement_reword",
            "project_root");

    /**
     * The tools {@code factory-git-mcp} exposes. They match the {@code @McpTool} names on its
     * {@code GitTools}. No current agent is given them.
     */
    static final Set<String> GIT = Set.of(
            "clone_repository",
            "repository_status",
            "write_file",
            "commit");

    /** Every tool {@code spec mcp serve} exposes. A name outside this set is some other server. */
    private static final Set<String> SERVER = Set.of(
            "list_requirements",
            "get_requirement",
            "validate_spec",
            "refine_requirement",
            "run_tests",
            "get_tdd_state",
            "start_refactor",
            "project_root",
            "project_inspect",
            "feature_list",
            "feature_read",
            "feature_create",
            "scenario_add",
            "scenario_update",
            "scenario_delete",
            "command_run",
            "requirement_reword",
            "requirement_mark_implemented",
            "requirement_create",
            "requirement_update",
            "requirement_delete",
            "requirement_ask",
            "requirement_decide",
            "step_definitions_find",
            "step_definition_create",
            "unit_test_create",
            "git_diff");

    private SpecMcpTools() {
    }

    /** Whether {@code agent} should be given the MCP tool named {@code tool}. */
    static boolean attach(AgentId agent, String tool) {
        if (GIT.contains(tool)) {
            return false;
        }
        if (!SERVER.contains(tool)) {
            return true;
        }
        return AgentId.READINESS.equals(agent) && CATALOG.contains(tool);
    }
}
