package com.davidparry.factory.adapter.agent;

import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * Which MCP tools the factory attaches. The spec tools are those of the spec server,
 * factory-spec-mcp, ported from the Rust spec-driven tool this factory's catalog was first modelled
 * after: they read and write the requirements and the specs of the project the server is rooted at,
 * across every requirements file that project holds and the files they include, and they keep that
 * structure and how the requirements connect. The catalog and design agents, which work from the
 * requirements, are given them for reading and for writing. Nothing makes an agent call them. An
 * agent given them is not given the session command tool, {@link #COMMAND}, whose commands could
 * write the catalog around the server; the survey and the judge keep it. Every call an agent makes
 * is {@code by: automatic} ({@link AutomaticToolCallback}), so the server's review decides what it
 * accepts, and no agent can mark a requirement accepted by a person or confirm an ask. Nor can an
 * agent record a request of its own words as an ask through {@code requirement_ask}: the factory
 * records the person's request as the ask before the catalog step, and an agent writes under it.
 * Nor can it add a file to the catalog through {@code include_add}, which the factory calls itself.
 * The architecture survey works from the index it is given and the readiness judge from the
 * document in its message, and neither is given them: their prompts call for no such tool, and
 * the schemas would spend the window their input needs. The Rust tool's tools that run or
 * generate code and tests, which factory-spec-mcp does not serve, stay off every agent, as do its
 * project and diff tools. The local Git MCP server's tools, named in {@link #GIT}, stay off every
 * agent. The factory calls {@code clone_repository} itself. {@link #CLIENT} is
 * {@code repositories_for_client}, and only the readiness judge is given it. A tool from any other
 * MCP server is left as it is.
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

    /**
     * The spec server's requirement and spec tools: reading every requirement and spec, and
     * writing them. They match the tool names factory-spec-mcp lists, apart from {@code include_add},
     * which only the factory calls.
     */
    static final Set<String> SPEC = Set.of(
            "list_requirements",
            "get_requirement",
            "feature_list",
            "feature_read",
            "validate_spec",
            "refine_requirement",
            "requirement_create",
            "requirement_reword",
            "requirement_update",
            "requirement_delete",
            "requirement_decide",
            "requirement_mark_implemented");

    /**
     * The spec tools that change the catalog's files, which the factory does itself, and the Rust spec
     * tool's that execute or generate code, tests or scenarios, read the project and its diff, or
     * record an ask in the caller's words. No agent is given them in this factory.
     */
    private static final Set<String> EXECUTION = Set.of(
            "include_add",
            "requirement_ask",
            "run_tests",
            "get_tdd_state",
            "start_refactor",
            "project_root",
            "project_inspect",
            "feature_create",
            "scenario_add",
            "scenario_update",
            "scenario_delete",
            "command_run",
            "step_definitions_find",
            "step_definition_create",
            "unit_test_create",
            "git_diff");

    /**
     * The session command server's tool. A command can write a checkout's catalog around the spec
     * server, so an agent given the spec tools is not given it.
     */
    static final String COMMAND = "run_command";

    private SpecMcpTools() {
    }

    /** Whether {@code tool} is one of the spec server's requirement and spec tools. */
    static boolean spec(String tool) {
        return SPEC.contains(tool);
    }

    /** Whether {@code agent} should be given the MCP tool named {@code tool}. */
    static boolean attach(AgentId agent, String tool) {
        if (GIT.contains(tool)) {
            return false;
        }
        if (CLIENT.contains(tool)) {
            return AgentId.READINESS.equals(agent);
        }
        if (EXECUTION.contains(tool)) {
            return false;
        }
        if (SPEC.contains(tool)) {
            return specAgent(agent);
        }
        if (COMMAND.equals(tool)) {
            return !specAgent(agent);
        }
        return true;
    }

    /** Whether {@code agent} is given the spec tools at all: not the survey, and not the judge. */
    static boolean specAgent(AgentId agent) {
        return !AgentId.ARCHITECTURE_SURVEY.equals(agent) && !AgentId.READINESS.equals(agent);
    }
}
