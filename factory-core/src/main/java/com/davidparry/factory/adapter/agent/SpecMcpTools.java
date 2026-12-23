package com.davidparry.factory.adapter.agent;

import java.util.HashSet;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * Which MCP tools the factory attaches. The spec tools are those of the spec server,
 * factory-spec-mcp, ported from the Rust spec-driven tool this factory's catalog was first modelled
 * after: they read and write the requirements and the specs of the project the server is rooted at,
 * across every requirements file that project holds and the files they include, and they keep that
 * structure and how the requirements connect. The catalog and design agents, which work from the
 * requirements, are given them for reading and for writing. The testing agents and the two
 * architecture reviews are given the requirement reads, {@link #SPEC_READS}, and the project reads,
 * {@link #PROJECT_READS}, and never a write: the factory writes the setup, scenarios, tests, stubs
 * and methods, and runs the tests, itself, so no agent can fake a red run and every write can be
 * taken back, and a review only judges what the steps before it wrote. The unit step, which places
 * the stubs and methods its tests call among the code that is there, and the reviews, which judge
 * where the components, the tasks and the code went, are also given the source reads,
 * {@link #SOURCE_READS}. Nothing makes an agent call them. An
 * agent given them is not given the session command tool, {@link #COMMAND}, whose commands could
 * write the catalog around the server; the survey and the judge keep it. Every call an agent makes
 * is {@code by: automatic} ({@link AutomaticToolCallback}), so the server's review decides what it
 * accepts, and no agent can mark a requirement accepted by a person or confirm an ask. Nor can an
 * agent record a request of its own words as an ask through {@code requirement_ask}: the factory
 * records the person's request as the ask before the catalog step, and an agent writes under it.
 * Nor can it add a file to the catalog through {@code include_add}, which the factory calls itself.
 * The architecture survey works from the index it is given and the readiness judge from the
 * document in its message, and neither is given them: their prompts call for no such tool, and
 * the schemas would spend the window their input needs. The tools that write a project's tests and
 * build or run its tests, and the Rust tool's that run or generate code or read a diff, stay off
 * every agent. The local Git MCP server's tools, named in {@link #GIT}, stay off every
 * agent. The factory calls {@code clone_repository} itself. {@link #CLIENT} is
 * {@code repositories_for_client}, and only the readiness judge is given it. Delivery is stricter:
 * the developer and final architecture reviewer receive only scoped spec, project and source
 * reads; the validator judges the applied diff and the reviewed tests without tools.
 * A tool from any other MCP server is left as it is for agents outside delivery.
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

    /** The spec server's tools that read the requirements and specs, and judge them without writing. */
    static final Set<String> SPEC_READS = Set.of(
            "list_requirements",
            "get_requirement",
            "feature_list",
            "feature_read",
            "validate_spec",
            "refine_requirement");

    /** The spec server's tools that write the requirements, apart from those only the factory calls. */
    static final Set<String> SPEC_WRITES = Set.of(
            "requirement_create",
            "requirement_reword",
            "requirement_update",
            "requirement_delete",
            "requirement_decide",
            "requirement_mark_implemented");

    /**
     * The spec server's requirement and spec tools: reading every requirement and spec, and
     * writing them. They match the tool names factory-spec-mcp lists, apart from {@code include_add},
     * which only the factory calls.
     */
    static final Set<String> SPEC = union(SPEC_READS, SPEC_WRITES);

    /**
     * The spec server's tools that read how the project builds and tests: its root, its units and their
     * test setup, the steps no step definition matches, and the phase its test runs left. Only the
     * agents in {@link #READERS} and the delivery agents that can read source are given them.
     */
    static final Set<String> PROJECT_READS = Set.of(
            "project_root",
            "project_inspect",
            "step_definitions_find",
            "get_tdd_state");

    /**
     * The spec server's tools that read a unit's source code: an outline of how it is organized, with
     * the conventions of its languages and frameworks, and lines of one of its files.
     */
    static final Set<String> SOURCE_READS = Set.of(
            "source_outline",
            "source_read");

    /**
     * The agents that write a project's tests, the review that reads them, and the review that reads the
     * design before it is written, which read the requirements and the project and write neither.
     */
    static final Set<AgentId> READERS = Set.of(AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT,
            AgentId.ARCHITECTURE_REVIEW, AgentId.ARCHITECTURE_DESIGN_REVIEW);

    /**
     * The agents given {@link #SOURCE_READS}: the unit step, which decides where new code goes among the
     * code there, the review, which judges where it went, and the design review, which judges where the
     * components and the tasks go before any code is written.
     */
    static final Set<AgentId> SOURCE_READERS = Set.of(AgentId.TESTS_UNIT, AgentId.ARCHITECTURE_REVIEW,
            AgentId.ARCHITECTURE_DESIGN_REVIEW);

    /**
     * The spec tools that change the catalog's files, the project's tests or its build, or run its
     * tests, which the factory does itself, and the Rust spec tool's that execute or generate code,
     * tests or scenarios, read the project's diff, or record an ask in the caller's words. No agent is
     * given them in this factory.
     */
    private static final Set<String> EXECUTION = Set.of(
            "include_add",
            "requirement_ask",
            "test_setup_apply",
            "feature_create",
            "scenario_add",
            "scenario_update",
            "scenario_delete",
            "test_source_write",
            "stub_write",
            "stub_methods_add",
            "run_tests",
            "start_refactor",
            "command_run",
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

    /**
     * Whether {@code tool} is one of the spec server's tools an agent may be given: a requirement, spec,
     * project or source tool.
     */
    static boolean spec(String tool) {
        return SPEC.contains(tool) || PROJECT_READS.contains(tool) || SOURCE_READS.contains(tool);
    }

    /** Whether {@code agent} should be given the MCP tool named {@code tool}. */
    static boolean attach(AgentId agent, String tool) {
        if (AgentId.DEVELOPMENT_IMPLEMENT.equals(agent) || AgentId.ARCHITECTURE_DELIVERY_REVIEW.equals(agent)) {
            return SPEC_READS.contains(tool) || PROJECT_READS.contains(tool) || SOURCE_READS.contains(tool);
        }
        if (AgentId.DEVELOPMENT_VALIDATE.equals(agent) || AgentId.BUILD_CHECK.equals(agent)) {
            return false;
        }
        if (GIT.contains(tool)) {
            return false;
        }
        if (CLIENT.contains(tool)) {
            return AgentId.READINESS.equals(agent);
        }
        if (EXECUTION.contains(tool)) {
            return false;
        }
        if (SPEC_READS.contains(tool)) {
            return specAgent(agent);
        }
        if (SPEC_WRITES.contains(tool)) {
            return specAgent(agent) && !READERS.contains(agent);
        }
        if (PROJECT_READS.contains(tool)) {
            return READERS.contains(agent);
        }
        if (SOURCE_READS.contains(tool)) {
            return SOURCE_READERS.contains(agent);
        }
        if (COMMAND.equals(tool)) {
            return !specAgent(agent);
        }
        return true;
    }

    /** Whether a pre-delivery agent is given the spec tools: not the survey, and not readiness. */
    private static boolean specAgent(AgentId agent) {
        return !AgentId.ARCHITECTURE_SURVEY.equals(agent) && !AgentId.READINESS.equals(agent);
    }

    private static Set<String> union(Set<String> first, Set<String> second) {
        Set<String> all = new HashSet<>(first);
        all.addAll(second);
        return Set.copyOf(all);
    }
}
