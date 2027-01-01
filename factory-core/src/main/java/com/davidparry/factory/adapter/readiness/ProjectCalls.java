package com.davidparry.factory.adapter.readiness;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.client.McpSyncClient;
import tools.jackson.databind.JsonNode;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;

/**
 * The calls the factory makes on a checkout's spec server for the testing steps, through
 * {@link McpCalls} as {@link SpecCalls} makes its own: it inspects how the project builds and tests,
 * applies a setup recipe to a unit, creates a feature file and adds a scenario to it, writes a test
 * source and a stub, adds stub methods to a type that exists, lists the steps no step definition
 * matches, outlines a unit's code for the review, runs a unit's tests, and marks delivered requirements
 * implemented. No agent is given these tools to write or run. A reply the server marks as an error, or one that is not its JSON,
 * is {@link SpecCalls.Refused}, in the server's own words.
 */
public final class ProjectCalls {

    /** The status {@code run_tests} answers with when this host runs no test. */
    static final String UNAVAILABLE = "unavailable";

    private ProjectCalls() {
    }

    /**
     * The security evidence {@code security_inspect} reads of {@code repository}. Each finding's evidence
     * is prefixed with the repository.
     */
    public static SecurityEvidence security(McpSyncClient client, String repository, AgentId step,
            AgentObserver observer) {
        JsonNode reply = SpecCalls.call(client, "security_inspect", Map.of(), step, observer);
        List<SecurityFinding> findings = new ArrayList<>();
        reply.path("findings").forEach(finding -> findings.add(new SecurityFinding(finding.path("area").asString(""),
                finding.path("severity").asString(""), finding.path("title").asString(""),
                repository + ": " + finding.path("evidence").asString(""), finding.path("remediation").asString(""),
                "")));
        return new SecurityEvidence(reply.path("summary").asString(""), findings);
    }

    /** The checkout of {@code repository}, cloned from {@code url}, as {@code project_inspect} reads it. */
    public static ProjectFacts.Checkout inspect(McpSyncClient client, String repository, String url, AgentId step,
            AgentObserver observer) {
        JsonNode reply = SpecCalls.call(client, "project_inspect", Map.of(), step, observer);
        List<ProjectFacts.Unit> units = new ArrayList<>();
        reply.path("units").forEach(unit -> units.add(unit(unit)));
        return new ProjectFacts.Checkout(repository, url, reply.path("fingerprint").asString(""), units, "");
    }

    private static ProjectFacts.Unit unit(JsonNode unit) {
        JsonNode build = unit.path("build");
        JsonNode types = unit.path("types");
        JsonNode layout = unit.path("layout");
        List<ProjectFacts.Framework> frameworks = new ArrayList<>();
        for (Map.Entry<String, JsonNode> kind : unit.path("frameworks").properties()) {
            kind.getValue().forEach(found -> frameworks.add(new ProjectFacts.Framework(found.path("id").asString(""),
                    kind.getKey(), found.path("wired").asBoolean(false), SpecCalls.strings(found.path("evidence")))));
        }
        return new ProjectFacts.Unit(unit.path("id").asString(""), unit.path("ecosystem").asString(""),
                SpecCalls.strings(unit.path("languages")),
                new ProjectFacts.Build(build.path("file").asString(""), build.path("launcher").asString(""),
                        build.path("runnable").asBoolean(false), SpecCalls.strings(build.path("missing"))),
                unit.path("basePackage").asString(""), SpecCalls.strings(types.path("production")),
                SpecCalls.strings(types.path("tests")), frameworks,
                new ProjectFacts.Layout(SpecCalls.strings(layout.path("production")),
                        SpecCalls.strings(layout.path("tests")), SpecCalls.strings(layout.path("testResources")),
                        layout.path("features").asString(""), layout.path("glue").asString("")),
                SpecCalls.strings(unit.path("gaps")), SpecCalls.strings(unit.path("recipes")),
                unit.path("testable").asBoolean(false));
    }

    /** Applies {@code choice}'s recipe to its unit, with the options the choice gives and the recipe's defaults for the rest. */
    public static Applied apply(McpSyncClient client, TestSetupPlan.Choice choice, AgentId step,
            AgentObserver observer) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("unit", choice.unit());
        arguments.put("recipe", choice.recipe());
        Map<String, Object> options = new LinkedHashMap<>();
        if (choice.spring() != null) {
            options.put("spring", choice.spring());
        }
        if (choice.glue() != null) {
            options.put("glue", choice.glue());
        }
        if (!options.isEmpty()) {
            arguments.put("options", options);
        }
        JsonNode reply = SpecCalls.call(client, "test_setup_apply", arguments, step, observer);
        return new Applied(SpecCalls.strings(reply.path("added")), SpecCalls.strings(reply.path("changed")));
    }

    /** Creates the feature file {@code path}, relative to the checkout, with its Feature line. */
    public static void feature(McpSyncClient client, String path, String name, AgentId step, AgentObserver observer) {
        SpecCalls.call(client, "feature_create", Map.of("path", path, "name", name), step, observer);
    }

    /** Adds {@code scenario} to the feature file {@code feature}, tagged with its requirement's id. */
    public static void scenario(McpSyncClient client, String feature, ScenarioDraft.Scenario scenario, AgentId step,
            AgentObserver observer) {
        SpecCalls.call(client, "scenario_add", Map.of("feature", feature, "req", scenario.requirementId(), "name",
                scenario.name(), "steps", scenario.steps()), step, observer);
    }

    /** Writes the new test source {@code path} of {@code unit}; the server refuses a file that is there already. */
    public static void source(McpSyncClient client, String unit, String path, String content, AgentId step,
            AgentObserver observer) {
        SpecCalls.call(client, "test_source_write", Map.of("unit", unit, "path", path, "content", content), step,
                observer);
    }

    /** Writes {@code stub} as a new production type of {@code unit}; its path, relative to the checkout. */
    public static String stub(McpSyncClient client, String unit, RedTests.Stub stub, AgentId step,
            AgentObserver observer) {
        List<Map<String, Object>> constructors = stub.constructors().stream()
                .map(constructor -> Map.<String, Object>of("parameters", parameters(constructor.parameters())))
                .toList();
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("unit", unit);
        arguments.put("type", stub.type());
        arguments.put("kind", stub.kind());
        arguments.put("imports", stub.imports());
        arguments.put("constructors", constructors);
        arguments.put("methods", methods(stub.methods()));
        return SpecCalls.call(client, "stub_write", arguments, step, observer).path("path").asString("");
    }

    /**
     * Adds the methods of {@code members} to its type, which exists in {@code unit}; the type's path,
     * relative to the checkout.
     */
    public static String members(McpSyncClient client, String unit, RedTests.Members members, AgentId step,
            AgentObserver observer) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("unit", unit);
        arguments.put("type", members.type());
        arguments.put("imports", members.imports());
        arguments.put("methods", methods(members.methods()));
        return SpecCalls.call(client, "stub_methods_add", arguments, step, observer).path("path").asString("");
    }

    private static List<Map<String, Object>> methods(List<RedTests.Method> methods) {
        return methods.stream()
                .map(method -> Map.<String, Object>of("name", method.name(), "returns", method.returns(), "parameters",
                        parameters(method.parameters()), "static", method.isStatic()))
                .toList();
    }

    private static List<Map<String, Object>> parameters(List<RedTests.Parameter> parameters) {
        return parameters.stream().map(parameter -> Map.<String, Object>of("type", parameter.type(), "name",
                parameter.name())).toList();
    }

    /**
     * Each step of {@code features}, feature files of {@code unit}, that no step definition matches, as
     * its feature, scenario and step, and each step definition or file the server could not read.
     */
    public static List<String> undefined(McpSyncClient client, String unit, List<String> features, AgentId step,
            AgentObserver observer) {
        JsonNode reply = SpecCalls.call(client, "step_definitions_find", Map.of("unit", unit, "features", features),
                step, observer);
        List<String> found = new ArrayList<>();
        reply.path("missing").forEach(missing -> found.add(missing.path("feature").asString("") + ", scenario \""
                + missing.path("scenario").asString("") + "\": no step definition matches \""
                + missing.path("step").asString("") + "\""));
        SpecCalls.strings(reply.path("unreadable")).forEach(unreadable -> found.add("unreadable: " + unreadable));
        return List.copyOf(found);
    }

    /**
     * The conventions of {@code unit}'s languages and frameworks and the outline of its files in
     * {@code packages} or declaring one of {@code types}, as the JSON {@code source_outline} replies with.
     */
    public static String outline(McpSyncClient client, String unit, List<String> packages, List<String> types,
            AgentId step, AgentObserver observer) {
        return SpecCalls.call(client, "source_outline", Map.of("unit", unit, "packages", packages, "types", types),
                step, observer).toString();
    }

    /**
     * Runs the tests of {@code unit} in the checkout of {@code repository}, as a run of {@code kind}.
     * Where this host runs no test, nothing ran, and the run is {@link TestRun#UNVERIFIED} for the
     * reasons the server gave.
     */
    public static TestRun run(McpSyncClient client, String repository, String unit, String kind, AgentId step,
            AgentObserver observer) {
        Map<String, Object> arguments = TestRun.BUILD.equals(kind) ? Map.of("unit", unit, "verify", true)
                : Map.of("unit", unit);
        JsonNode reply = SpecCalls.call(client, "run_tests", arguments, step, observer);
        String status = reply.path("status").asString("");
        if (UNAVAILABLE.equals(status)) {
            return TestRun.unverified(repository, unit, kind, SpecCalls.strings(reply.path("missing")));
        }
        List<TestRun.Outcome> outcomes = new ArrayList<>();
        reply.path("outcomes").forEach(outcome -> outcomes.add(new TestRun.Outcome(outcome.path("test").asString(""),
                outcome.path("outcome").asString(""), outcome.path("type").asString(""),
                outcome.path("message").asString(""), outcome.path("cause").asString(""))));
        if (TestRun.BUILD.equals(kind)) {
            // Only primary-suite passes can prove RED became GREEN; diagnostic outcomes are bounded and
            // may contain passes from other suites that have coincidentally identical test names.
            outcomes.removeIf(TestRun.Outcome::passed);
            SpecCalls.strings(reply.path("passedTests")).forEach(test ->
                    outcomes.add(new TestRun.Outcome(test, TestRun.PASSED, "", "", "")));
        }
        JsonNode exitCode = reply.path("exitCode");
        return new TestRun(repository, unit, kind, status, reply.path("compiled").asBoolean(false),
                exitCode.isNumber() ? exitCode.asInt(0) : null, reply.path("tests").asInt(0),
                reply.path("failures").asInt(0), reply.path("errors").asInt(0), reply.path("skipped").asInt(0), outcomes,
                reply.path("output").asString(""));
    }

    /** Marks a requirement implemented only when the spec server confirms its write. */
    public static void markImplemented(McpSyncClient client, String id, AgentId step, AgentObserver observer) {
        JsonNode reply = SpecCalls.call(client, "requirement_mark_implemented", Map.of("id", id), step, observer);
        if (!id.equals(reply.path("id").asString("")) || !"implemented".equals(reply.path("status").asString(""))
                || !reply.path("written").asBoolean(false)) {
            throw new SpecCalls.Refused("The spec server did not confirm marking the requirement implemented.");
        }
    }

    /** What a recipe added to a unit's build, and every file the server wrote, relative to the checkout. */
    public record Applied(List<String> added, List<String> changed) {

        public Applied {
            added = List.copyOf(added);
            changed = List.copyOf(changed);
        }
    }
}
