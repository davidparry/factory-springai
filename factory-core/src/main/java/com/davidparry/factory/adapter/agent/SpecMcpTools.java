package com.davidparry.factory.adapter.agent;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * Which MCP tools the factory attaches. The spec tools are those of the spec server,
 * factory-spec-mcp, ported from the Rust spec-driven tool this factory's catalog was first modelled
 * after: they read and write the requirements and the specs of the project the server is rooted at,
 * across every requirements file that project holds and the files they include, and they keep that
 * structure and how the requirements connect. The catalog and design agents, which work from the
 * requirements, are given the requirement reads, {@link #SPEC_READS}. The factory writes the
 * catalog's reply and the technical requirements through the same server, so the write tools,
 * {@link #SPEC_WRITES}, stay off every agent. The testing agents and the two architecture reviews
 * are given the requirement reads and the project reads, {@link #PROJECT_READS}, and never a write:
 * the factory writes the setup, scenarios, tests, stubs and methods, and runs the tests, itself, so
 * no agent can fake a red run and every write can be taken back, and a review only judges what the
 * steps before it wrote. The unit step, which places the stubs and methods its tests call among the
 * code that is there, and the reviews, which judge where the components, the tasks and the code
 * went, are also given the source reads, {@link #SOURCE_READS}. Nothing makes an agent call them.
 * {@link #COMMAND} stays off every agent: a command could write the catalog around the server. Every
 * call an agent makes is {@code by: automatic} ({@link AutomaticToolCallback}), so the server's
 * review decides what it accepts, and no agent can mark a requirement accepted by a person or
 * confirm an ask. Nor can an agent record a request of its own words as an ask through
 * {@code requirement_ask}: the factory records the person's request as the ask before the catalog
 * step, and the factory writes under it. Nor can it add a file to the catalog through
 * {@code include_add}, which the factory calls itself. The architecture survey works from the index
 * it is given and the readiness judge from the document in its message, and neither is given the
 * spec tools: their prompts call for no such tool, and the schemas would spend the window their
 * input needs. The tools that write a project's tests and build or run its tests, and the Rust
 * tool's that run or generate code or read a diff, stay off every agent. The local Git MCP server's
 * tools, named in {@link #GIT}, stay off every agent. The factory calls {@code clone_repository}
 * itself. {@link #CLIENT} is {@code repositories_for_client}, and only the readiness judge is given
 * it. Delivery is stricter: the developer and final architecture reviewer receive only scoped spec,
 * project and source reads; the validator judges the applied diff and the reviewed tests without
 * tools. A tool from any other MCP server is given only when the agent's pack lists it under
 * {@code mcp-tools}, and a factory-only tool stays denied even then. A later agent such as
 * {@code quality.judge} or {@code security.review} is added to the sets below, not to a default
 * that would give it every unknown tool.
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

    /**
     * The spec server's tools that write the requirements. The factory calls them itself. No agent is
     * given them.
     */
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

    /** The spec server's deterministic security scan. Only {@link AgentId#SECURITY_REVIEW} is given it. */
    static final String SECURITY_INSPECT = "security_inspect";

    /**
     * The agents given {@link #SPEC_READS} before delivery: the catalog and design agents, which work
     * from the requirements, and the testing agents and the two architecture reviews. Add a later
     * agent here when it should read the requirements.
     */
    static final Set<AgentId> SPEC_READERS = Set.of(AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_COMPONENTS,
            AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL,
            AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT, AgentId.ARCHITECTURE_REVIEW,
            AgentId.ARCHITECTURE_DESIGN_REVIEW);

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
     * A command tool a server may offer. A command can write a checkout's catalog around the spec
     * server, so no agent is given it.
     */
    static final String COMMAND = "run_command";

    /**
     * Tools the factory keeps for itself, or that can write a checkout around the spec server. Listing
     * one under a pack's {@code mcp-tools} does not give it to an agent.
     */
    private static final Set<String> FACTORY_ONLY = factoryOnly();

    private SpecMcpTools() {
    }

    /**
     * Whether {@code tool} is one of the spec server's tools an agent may be given: a requirement, spec,
     * project or source tool.
     */
    static boolean spec(String tool) {
        return SPEC.contains(tool) || PROJECT_READS.contains(tool) || SOURCE_READS.contains(tool)
                || SECURITY_INSPECT.equals(tool);
    }

    /** Whether {@code agent} should be given the MCP tool named {@code tool}, with no pack listing. */
    static boolean attach(AgentId agent, String tool) {
        return attach(agent, tool, List.of());
    }

    /**
     * Whether {@code agent} should be given the MCP tool named {@code tool}. {@code listed} is the
     * pack's {@code mcp-tools}: an unknown tool is given only when that list names it, and a
     * factory-only tool stays denied even then.
     */
    static boolean attach(AgentId agent, String tool, Collection<String> listed) {
        if (FACTORY_ONLY.contains(tool) || GIT.contains(tool)) {
            return false;
        }
        if (AgentId.QUALITY_JUDGE.equals(agent) || AgentId.ARCHITECTURE_SELECT.equals(agent)) {
            return false;
        }
        if (SECURITY_INSPECT.equals(tool)) {
            return AgentId.SECURITY_REVIEW.equals(agent);
        }
        if (AgentId.DEVELOPMENT_IMPLEMENT.equals(agent) || AgentId.ARCHITECTURE_DELIVERY_REVIEW.equals(agent)
                || AgentId.SECURITY_REVIEW.equals(agent)) {
            return SPEC_READS.contains(tool) || PROJECT_READS.contains(tool) || SOURCE_READS.contains(tool);
        }
        if (AgentId.DEVELOPMENT_VALIDATE.equals(agent) || AgentId.BUILD_CHECK.equals(agent)) {
            return false;
        }
        if (CLIENT.contains(tool)) {
            return AgentId.READINESS.equals(agent);
        }
        if (SPEC_READS.contains(tool)) {
            return SPEC_READERS.contains(agent);
        }
        if (PROJECT_READS.contains(tool)) {
            return READERS.contains(agent);
        }
        if (SOURCE_READS.contains(tool)) {
            return SOURCE_READERS.contains(agent);
        }
        return listed != null && listed.contains(tool);
    }

    private static Set<String> union(Set<String> first, Set<String> second) {
        Set<String> all = new HashSet<>(first);
        all.addAll(second);
        return Set.copyOf(all);
    }

    private static Set<String> factoryOnly() {
        Set<String> all = new HashSet<>(EXECUTION);
        all.addAll(SPEC_WRITES);
        all.add(COMMAND);
        return Set.copyOf(all);
    }
}
