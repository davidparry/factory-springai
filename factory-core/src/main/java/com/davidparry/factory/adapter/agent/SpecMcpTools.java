package com.davidparry.factory.adapter.agent;

import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * Which MCP tools the factory attaches. The spec harness server is not used. Every tool it
 * exposes stays off every agent, because the catalog is written by this factory's own tools.
 * The local Git MCP server's tools, named in {@link #GIT}, stay off every agent. The factory
 * calls {@code clone_repository} itself. {@link #CLIENT} is {@code repositories_for_client}, and
 * only the readiness judge is given it. A tool from any other MCP server is left as it is.
 */
final class SpecMcpTools {

    /**
     * The tools {@code factory-git-mcp} exposes. They match the {@code @McpTool} names on its
     * {@code GitTools}. No current agent is given them.
     */
    static final Set<String> GIT = Set.of(
            "clone_repository",
            "repository_status",
            "write_file",
            "commit");

    /**
     * The tool {@code factory-client-mcp} exposes. It matches the {@code @McpTool} name on its
     * {@code ClientTools}. Only {@link AgentId#READINESS} is given it.
     */
    static final Set<String> CLIENT = Set.of("repositories_for_client");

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
        if (CLIENT.contains(tool)) {
            return AgentId.READINESS.equals(agent);
        }
        return !SERVER.contains(tool);
    }
}
