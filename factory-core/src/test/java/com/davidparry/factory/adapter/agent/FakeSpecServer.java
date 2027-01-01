package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.domain.readiness.SpecDocument;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * A spec server over one checkout's catalog, for a test that starts no process. It answers the
 * calls the factory makes as factory-spec-mcp does: a file is included in the root's catalog and
 * written empty; an ask or a derived requirement is created in the file named, the root when none
 * is, and only in a file the catalog includes; a derived requirement is accepted by the server's
 * review, {@code by: automatic}, and recorded as a proposal on its ask; a criterion that is not
 * Given, When and Then is refused; deleting a derived requirement leaves its proposal pending and
 * the ask not ready; setting a proposal aside restores it; only {@code by: user} confirms an ask.
 * Validation finds the issues {@link #invalid} names.
 *
 * <p>Its project tools answer as the server's do over the checkout's files: the inspection, the step
 * matching, the test run and the outline answer with what {@link #inspection}, {@link #steps},
 * {@link #run} and {@link #outline} set; {@code maven-cucumber} adds to {@code pom.xml}, writes a
 * runner and adds a key to {@code junit-platform.properties}, {@code maven-junit-jupiter} changes
 * nothing, and any other recipe is refused; a feature file, a test source and a stub are written
 * only where no file is, a scenario only into a feature file that is there, and stub methods only
 * into a type's file that is there.
 */
final class FakeSpecServer {

    /** What the server offers: its requirement, spec and project tools, the factory's own, and tools no agent gets. */
    static final String[] TOOLS = { "list_requirements", "get_requirement", "requirement_ask", "requirement_create",
            "requirement_delete", "requirement_decide", "validate_spec", "refine_requirement", "include_add",
            "project_inspect", "step_definitions_find", "test_setup_apply", "feature_create", "scenario_add",
            "test_source_write", "stub_write", "run_tests", "source_outline", "source_read", "stub_methods_add",
            "security_inspect", "command_run" };

    /** The project tools, which answer over the checkout's files rather than its catalog. */
    private static final Set<String> PROJECT = Set.of("project_inspect", "step_definitions_find", "test_setup_apply",
            "feature_create", "scenario_add", "test_source_write", "stub_write", "stub_methods_add", "run_tests",
            "source_outline", "security_inspect");

    /** A Maven checkout with one unit at its root that runs JUnit and lacks Cucumber. */
    static final String INSPECTION = """
            {"root":"/work","fingerprint":"f1","git":{},"units":[{"id":".","ecosystem":"maven",
            "languages":["java"],"build":{"file":"pom.xml","root":".","launcher":"./mvnw","runnable":true,
            "missing":[]},"basePackage":"com.shop","types":{"production":["com.shop.Cart"],"tests":[]},
            "frameworks":{"unit":[{"id":"junit-jupiter","wired":true,"evidence":["spring-boot-starter-test"]}],
            "bdd":[],"platform":[]},"layout":{"production":["src/main/java"],"tests":["src/test/java"],
            "testResources":["src/test/resources"],"features":"src/test/resources/features","glue":""},
            "gaps":["bdd-missing"],"recipes":["maven-cucumber"],"testable":true}]}""";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final String ROOT = "requirements.json";

    private final Path checkout;

    private final Path folder;

    private final McpSyncClient client;

    private String inspection = INSPECTION;

    private String steps = "{\"missing\":[],\"unreadable\":[]}";

    private String run = "{\"status\":\"passed\",\"compiled\":true,\"exitCode\":0,\"tests\":1,\"outcomes\":[]}";

    private String outline = "{\"unit\":\".\",\"conventions\":{},\"files\":[],\"omitted\":0}";

    private String security = "{\"summary\":\"Scanned 1 files. Found 0 findings (0 critical, 0 high, 0 medium, 0 info).\",\"findings\":[]}";

    private final List<String> calls = new ArrayList<>();

    private final Map<String, String> refusals = new HashMap<>();

    private final Map<String, Integer> issued = new HashMap<>();

    private List<String> issues = List.of();

    FakeSpecServer(Path checkout) {
        this.checkout = checkout;
        this.folder = checkout.resolve("requirements");
        this.client = SpecSessionsTest.server(TOOLS);
        when(this.client.callTool(any(CallToolRequest.class))).thenAnswer(call -> answer(call.getArgument(0)));
    }

    McpSyncClient client() {
        return this.client;
    }

    /** Each call made on the server: its tool, then its arguments as JSON in key order. */
    List<String> calls() {
        return List.copyOf(this.calls);
    }

    /** Validation finds {@code issues} from now on; none makes the catalog valid again. */
    void invalid(String... issues) {
        this.issues = List.of(issues);
    }

    /** Every call on {@code tool} is refused with {@code message} from now on. */
    void refuse(String tool, String message) {
        this.refusals.put(tool, message);
    }

    void allow(String tool) {
        this.refusals.remove(tool);
    }

    /** {@code project_inspect} answers with {@code reply} from now on. */
    void inspection(String reply) {
        this.inspection = reply;
    }

    /** {@code step_definitions_find} answers with {@code reply} from now on. */
    void steps(String reply) {
        this.steps = reply;
    }

    /** {@code run_tests} answers with {@code reply} from now on. */
    void run(String reply) {
        this.run = reply;
    }

    /** {@code source_outline} answers with {@code reply} from now on. */
    void outline(String reply) {
        this.outline = reply;
    }

    /** {@code security_inspect} answers with {@code reply} from now on. */
    void security(String reply) {
        this.security = reply;
    }

    /** Calls {@code tool} as an agent's own tool call does, and answers with the server's reply. */
    String call(String tool, Map<String, Object> arguments) {
        CallToolResult result = this.client.callTool(new CallToolRequest(tool, arguments));
        return ((TextContent) result.content().getFirst()).text();
    }

    private CallToolResult answer(CallToolRequest request) {
        Map<String, Object> arguments = request.arguments() == null ? Map.of() : request.arguments();
        this.calls.add(request.name() + " " + JSON.writeValueAsString(sorted(arguments)));
        String refusal = this.refusals.get(request.name());
        if (refusal != null) {
            return result(refusal, true);
        }
        if (PROJECT.contains(request.name())) {
            try {
                return result(project(request.name(), arguments), false);
            }
            catch (IllegalArgumentException refused) {
                return result(refused.getMessage(), true);
            }
        }
        Map<String, ObjectNode> files = read();
        ObjectNode reply = JSON.createObjectNode();
        String problem = switch (request.name()) {
            case "include_add" -> include(files, arguments, reply);
            case "validate_spec" -> validate(reply);
            case "requirement_create" -> create(files, arguments, reply);
            case "requirement_delete" -> delete(files, arguments, reply);
            case "requirement_decide" -> decide(files, arguments, reply);
            default -> request.name() + " is not a tool the factory calls";
        };
        if (problem != null) {
            return result(problem, true);
        }
        write(files);
        return result(reply.toString(), false);
    }

    /** The reply of a project tool, which writes the checkout's files; a refusal is an {@link IllegalArgumentException}. */
    private String project(String tool, Map<String, Object> arguments) {
        ObjectNode reply = JSON.createObjectNode();
        switch (tool) {
            case "project_inspect" -> {
                return this.inspection;
            }
            case "step_definitions_find" -> {
                return this.steps;
            }
            case "run_tests" -> {
                return this.run;
            }
            case "source_outline" -> {
                return this.outline;
            }
            case "security_inspect" -> {
                return this.security;
            }
            case "test_setup_apply" -> setup(arguments.get("recipe").toString(), reply);
            case "feature_create" -> {
                String path = arguments.get("path").toString();
                create(path, "Feature: " + arguments.get("name") + "\n");
                reply.put("path", path);
            }
            case "scenario_add" -> {
                Path feature = this.checkout.resolve(arguments.get("feature").toString());
                if (!Files.isRegularFile(feature)) {
                    throw new IllegalArgumentException("Feature file " + arguments.get("feature") + " does not exist.");
                }
                StringBuilder scenario = new StringBuilder("\n  @" + arguments.get("req") + "\n  Scenario: "
                        + arguments.get("name") + "\n");
                ((List<?>) arguments.get("steps")).forEach(step -> scenario.append("    ").append(step).append('\n'));
                append(feature, scenario.toString());
                reply.put("scenario", arguments.get("name").toString());
            }
            case "test_source_write" -> {
                String path = arguments.get("path").toString();
                create(path, arguments.get("content").toString());
                reply.put("path", path).put("replaced", false);
            }
            case "stub_methods_add" -> members(arguments, reply);
            default -> {
                String type = arguments.get("type").toString();
                String path = "src/main/java/" + type.replace('.', '/') + ".java";
                create(path, "public class " + type.substring(type.lastIndexOf('.') + 1) + " {\n}\n");
                reply.put("path", path);
            }
        }
        return reply.toString();
    }

    private void setup(String recipe, ObjectNode reply) {
        ArrayNode added = reply.putArray("added");
        ArrayNode changed = reply.putArray("changed");
        if ("maven-junit-jupiter".equals(recipe)) {
            return;
        }
        if (!"maven-cucumber".equals(recipe)) {
            throw new IllegalArgumentException("No recipe '" + recipe + "' for unit .: its maven build takes "
                    + "[maven-junit-jupiter, maven-cucumber].");
        }
        append(this.checkout.resolve("pom.xml"), "<!-- cucumber-java -->\n");
        String runner = "src/test/java/com/shop/cucumber/RunCucumberTest.java";
        create(runner, "class RunCucumberTest {\n}\n");
        String properties = "src/test/resources/junit-platform.properties";
        append(this.checkout.resolve(properties), "cucumber.glue=com.shop.cucumber\n");
        added.add("io.cucumber:cucumber-java (test)");
        changed.add("pom.xml").add(runner).add(properties);
    }

    /** Adds each method named to the type's file before its last brace, throwing; a type with no file is refused. */
    @SuppressWarnings("unchecked")
    private void members(Map<String, Object> arguments, ObjectNode reply) {
        String type = arguments.get("type").toString();
        String path = "src/main/java/" + type.replace('.', '/') + ".java";
        Path file = this.checkout.resolve(path);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException(path + ": no top-level type " + type + " is declared there.");
        }
        String simple = type.substring(type.lastIndexOf('.') + 1);
        StringBuilder methods = new StringBuilder();
        ArrayNode added = reply.put("path", path).putArray("added");
        for (Map<String, Object> method : (List<Map<String, Object>>) arguments.get("methods")) {
            methods.append("\n    public ").append(method.get("returns")).append(' ').append(method.get("name"))
                    .append("() {\n        throw new UnsupportedOperationException(\"not implemented: ").append(simple)
                    .append('.').append(method.get("name")).append("\");\n    }\n");
            added.add(method.get("name") + "()");
        }
        try {
            String text = Files.readString(file);
            int close = text.lastIndexOf('}');
            Files.writeString(file, text.substring(0, close) + methods + text.substring(close));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void create(String path, String content) {
        Path file = this.checkout.resolve(path);
        if (Files.exists(file)) {
            throw new IllegalArgumentException(path + " exists already.");
        }
        append(file, content);
    }

    private static void append(Path file, String content) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, (Files.exists(file) ? Files.readString(file) : "") + content);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Puts the file {@code path} names, relative to the checkout, in the root's catalog, written empty. */
    private static String include(Map<String, ObjectNode> files, Map<String, Object> arguments, ObjectNode reply) {
        String file = arguments.get("path").toString();
        String path = file.substring("requirements/".length());
        array(files.get(ROOT), "includes").add(path);
        files.putIfAbsent(path, emptyFile());
        reply.put("file", file).put("parent", "requirements/" + ROOT).put("created", true).put("written", true);
        return null;
    }

    private String validate(ObjectNode reply) {
        reply.put("valid", this.issues.isEmpty());
        if (!this.issues.isEmpty()) {
            ArrayNode list = reply.putArray("issues");
            this.issues.forEach(list::add);
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private String create(Map<String, ObjectNode> files, Map<String, Object> arguments, ObjectNode reply) {
        String file = arguments.containsKey("file")
                ? arguments.get("file").toString().substring("requirements/".length()) : ROOT;
        if (!files.containsKey(file)) {
            return "requirements/" + file + " is not in the catalog: include it first";
        }
        ObjectNode item = JSON.createObjectNode();
        if (arguments.containsKey("request")) {
            String request = arguments.get("request").toString();
            item.put("id", next(files, "ASK")).put("type", "ask_requirement").put("title", request)
                    .put("request", request);
            item.putArray("derived");
            item.putArray("proposals");
        }
        else {
            List<String> criteria = (List<String>) arguments.get("acceptance_criteria");
            for (String criterion : criteria) {
                if (!SpecDocument.phrased(criterion)) {
                    return "acceptance criterion \"" + criterion + "\" is not Given/When/Then";
                }
            }
            String id = next(files, "REQ");
            String title = arguments.get("title").toString();
            item.put("id", id).put("title", title).put("story", arguments.get("story").toString());
            ArrayNode list = item.putArray("acceptanceCriteria");
            criteria.forEach(list::add);
            item.putObject("acceptance").put("by", "automatic");
            Object parent = arguments.get("parent");
            if (parent != null) {
                ObjectNode ask = find(files, parent.toString());
                if (ask == null || !isAsk(ask)) {
                    return parent + " is not an ask";
                }
                item.put("parent", parent.toString());
                array(ask, "derived").add(id);
                ArrayNode proposals = array(ask, "proposals");
                int number = proposals.size() + 1;
                proposals.addObject().put("number", number).put("title", title).put("status", "accepted")
                        .put("requirement", id);
            }
        }
        array(files.get(file), "requirements").add(item);
        reply.put("id", item.path("id").asString(""));
        return null;
    }

    private String delete(Map<String, ObjectNode> files, Map<String, Object> arguments, ObjectNode reply) {
        String id = arguments.get("id").toString();
        ObjectNode item = find(files, id);
        if (item == null) {
            return "there is no requirement " + id;
        }
        List<String> gone = new ArrayList<>(List.of(id));
        if (isAsk(item)) {
            List<String> derived = strings(item.path("derived"));
            if (!derived.isEmpty() && !Boolean.TRUE.equals(arguments.get("cascade"))) {
                return id + " has derived requirements: delete them first, or pass cascade";
            }
            gone.addAll(derived);
        }
        else {
            ObjectNode ask = find(files, item.path("parent").asString(""));
            if (ask != null) {
                ArrayNode derived = array(ask, "derived");
                for (int index = derived.size() - 1; index >= 0; index--) {
                    if (id.equals(derived.get(index).asString(""))) {
                        derived.remove(index);
                    }
                }
                for (JsonNode proposal : array(ask, "proposals")) {
                    if (id.equals(proposal.path("requirement").asString(""))) {
                        ((ObjectNode) proposal).put("status", "pending").put("reason", id + " was deleted")
                                .remove("requirement");
                    }
                }
                if (ask.has("decomposition")) {
                    ((ObjectNode) ask.get("decomposition")).put("ready", false);
                }
            }
        }
        for (ObjectNode node : files.values()) {
            ArrayNode requirements = array(node, "requirements");
            for (int index = requirements.size() - 1; index >= 0; index--) {
                if (gone.contains(requirements.get(index).path("id").asString(""))) {
                    requirements.remove(index);
                }
            }
        }
        ArrayNode deleted = reply.putArray("deleted");
        gone.forEach(deleted::add);
        return null;
    }

    @SuppressWarnings("unchecked")
    private String decide(Map<String, ObjectNode> files, Map<String, Object> arguments, ObjectNode reply) {
        String id = arguments.get("id").toString();
        ObjectNode ask = find(files, id);
        if (ask == null || !isAsk(ask)) {
            return id + " is not an ask";
        }
        ArrayNode proposals = array(ask, "proposals");
        for (Map<String, Object> excluded : (List<Map<String, Object>>) arguments.getOrDefault("exclude", List.of())) {
            proposal(proposals, (Integer) excluded.get("number")).put("status", "excluded")
                    .put("reason", excluded.get("reason").toString());
        }
        ObjectNode decomposition = ask.has("decomposition") ? (ObjectNode) ask.get("decomposition")
                : ask.putObject("decomposition");
        if (Boolean.TRUE.equals(arguments.get("confirmed"))) {
            if (!"user".equals(arguments.get("by"))) {
                return "only a person confirms an ask: by has to be user";
            }
            for (Integer number : (List<Integer>) arguments.getOrDefault("accept", List.of())) {
                ObjectNode proposal = proposal(proposals, number).put("status", "accepted");
                ObjectNode requirement = find(files, proposal.path("requirement").asString(""));
                if (requirement != null) {
                    requirement.putObject("acceptance").put("by", "user");
                }
            }
            decomposition.put("confirmed", true);
        }
        List<String> reasons = new ArrayList<>();
        for (JsonNode proposal : proposals) {
            String status = proposal.path("status").asString("");
            if (status.equals("pending") || status.equals("rejected")) {
                reasons.add("proposal " + proposal.path("number").asInt() + " is " + status);
            }
        }
        decomposition.put("ready", reasons.isEmpty());
        reply.put("ready", reasons.isEmpty());
        if (!reasons.isEmpty()) {
            ArrayNode list = reply.putArray("reasons");
            reasons.forEach(list::add);
        }
        return null;
    }

    private String next(Map<String, ObjectNode> files, String prefix) {
        int highest = this.issued.getOrDefault(prefix, 0);
        for (ObjectNode node : files.values()) {
            for (JsonNode requirement : node.path("requirements")) {
                String id = requirement.path("id").asString("");
                if (id.matches(prefix + "-\\d+")) {
                    highest = Math.max(highest, Integer.parseInt(id.substring(prefix.length() + 1)));
                }
            }
        }
        this.issued.put(prefix, highest + 1);
        return "%s-%03d".formatted(prefix, highest + 1);
    }

    private Map<String, ObjectNode> read() {
        Map<String, ObjectNode> files = new LinkedHashMap<>();
        ObjectNode root = load(ROOT);
        files.put(ROOT, root);
        for (JsonNode include : root.path("includes")) {
            String path = include.asString("");
            files.put(path, Files.isRegularFile(this.folder.resolve(path)) ? load(path) : emptyFile());
        }
        return files;
    }

    private ObjectNode load(String path) {
        try {
            return (ObjectNode) JSON.readTree(Files.readString(this.folder.resolve(path)));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void write(Map<String, ObjectNode> files) {
        try {
            for (Map.Entry<String, ObjectNode> file : files.entrySet()) {
                Path path = this.folder.resolve(file.getKey());
                Files.createDirectories(path.getParent());
                Files.writeString(path, file.getValue().toString());
            }
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static ObjectNode find(Map<String, ObjectNode> files, String id) {
        for (ObjectNode node : files.values()) {
            for (JsonNode requirement : node.path("requirements")) {
                if (requirement.path("id").asString("").equals(id)) {
                    return (ObjectNode) requirement;
                }
            }
        }
        return null;
    }

    private static ObjectNode proposal(ArrayNode proposals, int number) {
        for (JsonNode proposal : proposals) {
            if (proposal.path("number").asInt() == number) {
                return (ObjectNode) proposal;
            }
        }
        throw new IllegalArgumentException("there is no proposal " + number);
    }

    private static boolean isAsk(JsonNode item) {
        return "ask_requirement".equals(item.path("type").asString(""));
    }

    private static ArrayNode array(ObjectNode node, String name) {
        return node.has(name) ? (ArrayNode) node.get(name) : node.putArray(name);
    }

    private static List<String> strings(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asString("")));
        return values;
    }

    private static ObjectNode emptyFile() {
        ObjectNode file = JSON.createObjectNode();
        file.putArray("requirements");
        return file;
    }

    private static Object sorted(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> keyed = new TreeMap<>();
            map.forEach((key, entry) -> keyed.put(key.toString(), sorted(entry)));
            return keyed;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(FakeSpecServer::sorted).toList();
        }
        return value;
    }

    private static CallToolResult result(String text, boolean error) {
        return new CallToolResult(List.of(new TextContent(text)), error, null, Map.of());
    }
}
