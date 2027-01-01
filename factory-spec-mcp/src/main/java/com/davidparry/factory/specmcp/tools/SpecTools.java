package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.specmcp.catalog.CatalogFiles;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.features.FeatureEdit;
import com.davidparry.factory.specmcp.features.ProjectFeatures;
import com.davidparry.factory.specmcp.project.MemberStubs;
import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.project.Stubs;
import com.davidparry.factory.specmcp.project.TestSetup;
import com.davidparry.factory.specmcp.project.TestSources;
import com.davidparry.factory.specmcp.project.runner.Processes;
import com.davidparry.factory.specmcp.project.runner.TestRunner;

import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * The spec tools of one project root, as MCP tool specifications. Names, descriptions and input schemas
 * come from {@code spec-tools.json}, which keeps the definitions the factory was built against word for
 * word; each name is bound here to its handler. Calls run one at a time, so a write never interleaves with
 * another read or write of the same catalog, and a refusal comes back as an error result rather than a
 * protocol error.
 */
public final class SpecTools {

    private static final Logger log = LoggerFactory.getLogger(SpecTools.class);

    private static final String DEFINITIONS = "/spec-tools.json";

    private static final Set<String> WORDED = Set.of("requirement_create", "requirement_reword",
            "requirement_update", "requirement_delete", "requirement_decide", "include_add");

    private final Map<String, Function<Arguments, Object>> handlers;

    private final Object lock = new Object();

    /** The tools for the project at {@code root}, a real path, with test runs off. */
    public SpecTools(Path root) {
        this(root, RunSettings.OFF);
    }

    /** The tools for the project at {@code root}, a real path, running tests as {@code settings} allow. */
    public SpecTools(Path root, RunSettings settings) {
        CatalogFiles files = new CatalogFiles(root);
        ProjectFeatures features = new ProjectFeatures(root);
        SpecReads reads = new SpecReads(files, features);
        SpecWrites writes = new SpecWrites(root, files, features);
        ProjectInspector inspector = new ProjectInspector(root, settings);
        ProjectReads project = new ProjectReads(root, inspector, features);
        ProjectWrites changes = new ProjectWrites(inspector, new FeatureEdit(root), new TestSetup(root),
                new TestSources(root), new Stubs(root), new MemberStubs(root),
                new TestRunner(root, settings, Processes.system(), Clock.systemUTC()));
        this.handlers = Map.ofEntries(
                Map.entry("list_requirements", reads::list),
                Map.entry("get_requirement", reads::get),
                Map.entry("feature_list", reads::featureList),
                Map.entry("feature_read", reads::featureRead),
                Map.entry("validate_spec", reads::validate),
                Map.entry("refine_requirement", reads::refine),
                Map.entry("requirement_create", writes::create),
                Map.entry("requirement_reword", writes::reword),
                Map.entry("requirement_update", writes::update),
                Map.entry("requirement_delete", writes::delete),
                Map.entry("requirement_decide", writes::decide),
                Map.entry("requirement_mark_implemented", writes::markImplemented),
                Map.entry("include_add", writes::include),
                Map.entry("project_root", project::root),
                Map.entry("get_tdd_state", project::tddState),
                Map.entry("project_inspect", project::inspect),
                Map.entry("step_definitions_find", project::steps),
                Map.entry("test_setup_apply", changes::setup),
                Map.entry("feature_create", changes::featureCreate),
                Map.entry("scenario_add", changes::scenarioAdd),
                Map.entry("scenario_update", changes::scenarioUpdate),
                Map.entry("scenario_delete", changes::scenarioDelete),
                Map.entry("test_source_write", changes::sourceWrite),
                Map.entry("stub_write", changes::stubWrite),
                Map.entry("run_tests", changes::runTests),
                Map.entry("source_outline", project::outline),
                Map.entry("source_read", project::read),
                Map.entry("stub_methods_add", changes::stubMethodsAdd),
                Map.entry("security_inspect", project::security));
    }

    /** The tool definitions, in the order they are served. */
    public static List<Tool> definitions() {
        return read().stream().map(definition -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> schema = (Map<String, Object>) definition.get("inputSchema");
            return Tool.builder()
                .name((String) definition.get("name"))
                .description((String) definition.get("description"))
                .inputSchema(schema)
                .build();
        }).toList();
    }

    /** Every tool, bound to its handler. */
    public List<SyncToolSpecification> specifications() {
        return definitions().stream()
            .map(tool -> SyncToolSpecification.builder()
                .tool(tool)
                .callHandler((exchange, request) -> call(tool.name(), request.arguments()))
                .build())
            .toList();
    }

    /** Run the tool {@code name} with {@code arguments}. */
    public CallToolResult call(String name, Map<String, Object> arguments) {
        Function<Arguments, Object> handler = this.handlers.get(name);
        if (handler == null) {
            return Replies.error("No tool named " + name + ".");
        }
        synchronized (this.lock) {
            try {
                return Replies.json(handler.apply(new Arguments(arguments)));
            }
            catch (SpecException ex) {
                return Replies.error(WORDED.contains(name) ? Replies.worded(ex.getMessage()) : ex.getMessage());
            }
            catch (RuntimeException ex) {
                log.error("The {} tool failed", name, ex);
                return Replies.error("The " + name + " tool failed: " + ex);
            }
        }
    }

    private static List<Map<String, Object>> read() {
        return JsonMapper.builder().build().readValue(SpecTools.class.getResourceAsStream(DEFINITIONS),
                new TypeReference<List<Map<String, Object>>>() {
                });
    }
}
