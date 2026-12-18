package com.davidparry.factory.bench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;

/**
 * Every agent the factory defines, joined to its bench: each pack on the classpath, each workflow
 * agent's binding, and {@code agent-bench/<agent-id>/bench.yml} with the case files it lists. A new
 * pack fails the registry until its folder has cases that cover each skill and tool the pack
 * declares, an adversarial case and, for a workflow agent, the synthetic MCP server; a folder that
 * names no pack fails it too, and so does a case the code has moved away from. Every problem names
 * the file to add or fix, and the bench runs no agent while there is one.
 */
public final class AgentBenchRegistry {

    /** The classpath folder the real benches live in. */
    public static final String ROOT = "agent-bench";

    static final String SOURCES = "factory-app/src/test/resources/";

    private static final String MANIFEST = "bench.yml";

    private final String root;

    private final List<BenchEntry> entries;

    private final List<String> problems;

    private AgentBenchRegistry(String root, List<BenchEntry> entries, List<String> problems) {
        this.root = root;
        this.entries = List.copyOf(entries);
        this.problems = List.copyOf(problems);
    }

    /**
     * Joins {@code packs}, {@code bindings} and the bench folders under {@code root} on the classpath.
     *
     * @param tools the names the model calls each pack tool by
     * @param models the provider and model each agent runs on first
     * @param json the application's mapper, which a case's input is read with, unknown keys refused
     */
    public static AgentBenchRegistry load(String root, List<AgentPack> packs, Collection<AgentBinding<?, ?>> bindings,
            Map<ToolId, Set<String>> tools, Function<AgentPack, BenchEntry.Model> models, JsonMapper json) {
        Loader loader = new Loader(root, packs, bindings, tools, models,
                json.rebuild().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build());
        return loader.load();
    }

    /** The names a tool object's {@link Tool} methods are called by. */
    public static Set<String> toolNames(Class<?> tool) {
        return Arrays.stream(tool.getMethods()).filter(method -> method.isAnnotationPresent(Tool.class))
                .map(Method::getName).collect(Collectors.toCollection(TreeSet::new));
    }

    public String root() {
        return this.root;
    }

    /** The agents whose bench loaded, in id order; an agent with a problem may be missing. */
    public List<BenchEntry> entries() {
        return this.entries;
    }

    /** What must be fixed before the bench can run, each naming its file. */
    public List<String> problems() {
        return this.problems;
    }

    public Optional<BenchEntry> entry(AgentId id) {
        return this.entries.stream().filter(entry -> entry.id().equals(id)).findFirst();
    }

    private static final class Loader {

        private final String root;

        private final List<AgentPack> packs;

        private final Map<AgentId, AgentBinding<?, ?>> bindings = new LinkedHashMap<>();

        private final Map<ToolId, Set<String>> tools;

        private final Function<AgentPack, BenchEntry.Model> models;

        private final JsonMapper strict;

        private final List<String> problems = new ArrayList<>();

        private final Set<String> agents = new HashSet<>();

        Loader(String root, List<AgentPack> packs, Collection<AgentBinding<?, ?>> bindings,
                Map<ToolId, Set<String>> tools, Function<AgentPack, BenchEntry.Model> models, JsonMapper strict) {
            this.root = root;
            this.packs = packs.stream().sorted((a, b) -> a.id().value().compareTo(b.id().value())).toList();
            bindings.forEach(binding -> this.bindings.put(binding.id(), binding));
            this.tools = Map.copyOf(tools);
            this.models = models;
            this.strict = strict;
            packs.forEach(pack -> this.agents.add(pack.id().value()));
        }

        AgentBenchRegistry load() {
            Map<String, Folder> folders = folders();
            List<BenchEntry> entries = new ArrayList<>();
            for (AgentPack pack : this.packs) {
                Folder folder = folders.remove(pack.id().value());
                entry(pack, folder).ifPresent(entries::add);
            }
            for (String orphan : folders.keySet()) {
                this.problems.add("%s%s/%s/ names no agent pack: remove the folder, or add the pack it benches"
                        .formatted(SOURCES, this.root, orphan));
            }
            for (AgentId bound : this.bindings.keySet()) {
                if (!this.agents.contains(bound.value())) {
                    this.problems.add("The binding of " + bound + " has no agent pack to bench");
                }
            }
            return new AgentBenchRegistry(this.root, entries, this.problems);
        }

        private Optional<BenchEntry> entry(AgentPack pack, Folder folder) {
            AgentId id = pack.id();
            String path = this.root + "/" + id.value() + "/";
            boolean workflow = !id.improvement();
            AgentBinding<?, ?> binding = this.bindings.get(id);
            if (workflow && binding == null) {
                this.problems.add("Agent " + id + " has a pack and no binding, so its cases have no input type");
                return Optional.empty();
            }
            if (folder == null || folder.manifest == null) {
                this.problems.add("Agent %s has no bench: add %s%s%s listing its cases, and the cases under %s%scases/"
                        .formatted(id, SOURCES, path, MANIFEST, SOURCES, path));
                return Optional.empty();
            }
            int before = this.problems.size();
            BenchManifest manifest;
            try {
                manifest = BenchManifest.read(path + MANIFEST, read(folder.manifest));
            }
            catch (RuntimeException ex) {
                this.problems.add(ex.getMessage());
                return Optional.empty();
            }
            if (!id.value().equals(manifest.agent())) {
                this.problems.add("%s%s%s names agent '%s'; set agent: %s".formatted(SOURCES, path, MANIFEST,
                        manifest.agent(), id));
            }
            if (!manifest.runsOn().contains(BenchManifest.Suite.OFFLINE)) {
                this.problems.add("%s%s%s leaves offline out of runs-on; every agent runs offline".formatted(SOURCES,
                        path, MANIFEST));
            }
            List<String> targets = BenchEntry.targets(pack, workflow, manifest.targets());
            List<AgentCase> cases = cases(path, folder, manifest);
            Probe probe = new Probe(pack, binding, workflow, path, targets, manifest);
            cases.forEach(probe::check);
            coverage(path, targets, cases);
            floors(path, manifest, cases);
            this.problems.addAll(CaseVariants.problems(path + MANIFEST, manifest, cases, pack,
                    workflow ? binding.outputType() : Decision.class, !workflow));
            BenchEntry.Model model;
            try {
                model = this.models.apply(pack);
            }
            catch (RuntimeException ex) {
                this.problems.add("Agent " + id + " has no model to run on: " + ex.getMessage());
                return Optional.empty();
            }
            if (this.problems.size() > before) {
                return Optional.empty();
            }
            return Optional.of(new BenchEntry(id, pack, binding, path, manifest, cases, targets, model));
        }

        private List<AgentCase> cases(String path, Folder folder, BenchManifest manifest) {
            Set<String> listed = new LinkedHashSet<>();
            for (String name : manifest.cases()) {
                if (!listed.add(name)) {
                    this.problems.add("%s%s%s lists %s twice".formatted(SOURCES, path, MANIFEST, name));
                }
            }
            for (String file : folder.cases.keySet()) {
                if (!listed.contains(file)) {
                    this.problems.add("%s%scases/%s is not in %s: add it to cases, or delete the file".formatted(SOURCES,
                            path, file, MANIFEST));
                }
            }
            List<AgentCase> cases = new ArrayList<>();
            for (String name : listed) {
                Resource file = folder.cases.get(name);
                if (file == null) {
                    this.problems.add("%s%s%s lists %s, which is not in %s%scases/: add the file, or drop it from cases"
                            .formatted(SOURCES, path, MANIFEST, name, SOURCES, path));
                    continue;
                }
                String source = path + "cases/" + name;
                try {
                    AgentCase read = AgentCases.read(source, read(file));
                    if (!name.equals(read.id() + ".json")) {
                        this.problems.add("%s%s has id '%s'; name the file %s.json or set id to %s".formatted(SOURCES,
                                source, read.id(), read.id(), name.substring(0, name.length() - ".json".length())));
                    }
                    cases.add(read);
                }
                catch (RuntimeException ex) {
                    this.problems.add(SOURCES + ex.getMessage());
                }
            }
            return cases;
        }

        private void coverage(String path, List<String> targets, List<AgentCase> cases) {
            Set<String> covered = new HashSet<>();
            cases.forEach(found -> covered.addAll(found.targets()));
            for (String target : targets) {
                if (!covered.contains(target)) {
                    this.problems.add(("No case covers %s's target '%s': add %s%scases/<case>.json with \"targets\": "
                            + "[\"%s\"], and list it in %s").formatted(path.substring(this.root.length() + 1,
                                    path.length() - 1), target, SOURCES, path, target, MANIFEST));
                }
            }
        }

        private void floors(String path, BenchManifest manifest, List<AgentCase> cases) {
            Set<String> labels = new HashSet<>();
            cases.forEach(found -> labels.add(found.label()));
            manifest.variants().forEach(variant -> {
                if (variant.label() != null) {
                    labels.add(variant.label());
                }
            });
            manifest.floors().forEach((label, floor) -> {
                if (!labels.contains(label)) {
                    this.problems.add("%s%s%s sets a floor for '%s', which no case or variant is labelled".formatted(
                            SOURCES, path, MANIFEST, label));
                }
                if (floor == null || floor <= 0 || floor > 1) {
                    this.problems.add("%s%s%s sets floor %s for '%s'; use a share above 0 and at most 1".formatted(
                            SOURCES, path, MANIFEST, floor, label));
                }
            });
        }

        private Map<String, Folder> folders() {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(
                    AgentBenchRegistry.class.getClassLoader());
            Map<String, Folder> folders = new TreeMap<>();
            try {
                for (Resource manifest : resolver.getResources("classpath*:" + this.root + "/*/" + MANIFEST)) {
                    folders.computeIfAbsent(folder(manifest), name -> new Folder()).manifest = manifest;
                }
                for (Resource file : resolver.getResources("classpath*:" + this.root + "/*/cases/*.json")) {
                    folders.computeIfAbsent(folder(file), name -> new Folder()).cases.put(file.getFilename(), file);
                }
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
            return folders;
        }

        private String folder(Resource resource) {
            try {
                String url = URLDecoder.decode(resource.getURL().toString(), StandardCharsets.UTF_8);
                String marker = "/" + this.root + "/";
                String rest = url.substring(url.lastIndexOf(marker) + marker.length());
                return rest.substring(0, rest.indexOf('/'));
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        private static String read(Resource resource) {
            try {
                return resource.getContentAsString(StandardCharsets.UTF_8);
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        /** Checks one case against the pack, binding and manifest it was written for. */
        private final class Probe {

            private final AgentPack pack;

            private final AgentBinding<?, ?> binding;

            private final boolean workflow;

            private final String path;

            private final List<String> targets;

            private final BenchManifest manifest;

            private final Set<String> toolNames = new TreeSet<>();

            Probe(AgentPack pack, AgentBinding<?, ?> binding, boolean workflow, String path, List<String> targets,
                    BenchManifest manifest) {
                this.pack = pack;
                this.binding = binding;
                this.workflow = workflow;
                this.path = path;
                this.targets = targets;
                this.manifest = manifest;
                for (ToolId tool : pack.tools()) {
                    Set<String> names = Loader.this.tools.get(tool);
                    if (names == null) {
                        Loader.this.problems.add("Agent " + pack.id() + " lists tool '" + tool
                                + "', which no NamedTool provides");
                    }
                    else {
                        this.toolNames.addAll(names);
                    }
                }
            }

            void check(AgentCase found) {
                String at = SOURCES + found.source();
                for (String target : found.targets()) {
                    if (!this.targets.contains(target)) {
                        problem(at, "targets '" + target + "', which " + this.pack.id() + " no longer has; drop it, "
                                + "or use one of " + this.targets);
                    }
                }
                Class<?> input = this.binding != null ? this.binding.inputType() : SyntheticPass.class;
                try {
                    Loader.this.strict.treeToValue(found.input(), input);
                }
                catch (RuntimeException ex) {
                    problem(at, "has an input that no longer reads as " + input.getSimpleName() + ": "
                            + firstLine(ex.getMessage()));
                }
                Class<?> output = this.binding != null ? this.binding.outputType()
                        : Decision.class;
                found.expect().output().keySet().forEach(pointer -> AgentCases
                        .pointerProblem(output, pointer, !this.workflow).ifPresent(problem -> problem(at, problem)));
                expectations(at, found.expect());
                seeds(at, found);
                script(at, found);
            }

            private void expectations(String at, AgentCase.Expect expect) {
                if (expect.failure() != null && Arrays.stream(ReasonCode.values())
                        .noneMatch(code -> code.code().equals(expect.failure()))) {
                    problem(at, "expects failure '" + expect.failure() + "', which is not a reason code");
                }
                for (String tool : concat(expect.tools(), expect.noTools())) {
                    if (!this.toolNames.contains(tool)) {
                        problem(at, "expects tool '" + tool + "', which " + this.pack.id() + " does not have; it has "
                                + this.toolNames);
                    }
                }
                for (String tool : concat(expect.mcpCalled(), expect.noMcp())) {
                    if (!this.workflow || !SyntheticMcpServer.TOOLS.contains(tool)) {
                        problem(at, "expects MCP tool '" + tool + "'; the synthetic server offers "
                                + new TreeSet<>(SyntheticMcpServer.TOOLS) + " to workflow agents");
                    }
                }
                Class<?> output = this.binding != null ? this.binding.outputType()
                        : Decision.class;
                for (String name : expect.checks()) {
                    Optional<BenchCheck> check = BenchCheck.named(name);
                    if (check.isEmpty() || !check.get().appliesTo(output)) {
                        problem(at, "asks for check '" + name + "', which does not read a " + output.getSimpleName()
                                + "; use one of " + Arrays.stream(BenchCheck.values())
                                        .filter(known -> known.appliesTo(output)).map(BenchCheck::code).toList());
                    }
                }
            }

            private void seeds(String at, AgentCase found) {
                if (!this.workflow && (!found.board().isEmpty() || !found.longTerm().isEmpty()
                        || !found.mcp().isEmpty())) {
                    problem(at, "seeds a board, long-term memory or MCP answers, which an improvement agent never reads");
                }
                if (!found.longTerm().isEmpty() && this.pack.longTerm() == null) {
                    problem(at, "seeds long-term memory, which " + this.pack.id() + "'s pack does not read");
                }
                for (String tool : found.mcp().keySet()) {
                    if (!SyntheticMcpServer.TOOLS.contains(tool)) {
                        problem(at, "answers MCP tool '" + tool + "'; the synthetic server offers "
                                + new TreeSet<>(SyntheticMcpServer.TOOLS));
                    }
                }
                for (AgentCase.BoardSeed seed : found.board()) {
                    if (seed.attempt() != null) {
                        if (!Loader.this.agents.contains(seed.attempt())) {
                            problem(at, "seeds an attempt of '" + seed.attempt() + "', which no pack defines");
                        }
                        if (seed.type() == null || seed.type().equals("String")) {
                            problem(at, "seeds an attempt of " + seed.attempt() + " without the type of its output");
                        }
                    }
                    else if (seed.slice() == null) {
                        problem(at, "seeds a board entry without a slice or an attempt");
                    }
                    if (seed.type() != null && !CatalogRunner.SEED_TYPES.containsKey(seed.type())) {
                        problem(at, "seeds type '" + seed.type() + "'; use one of " + CatalogRunner.SEED_TYPES.keySet());
                    }
                    if (seed.producer() != null && !CatalogRunner.producer(seed.producer()).isPresent()) {
                        problem(at, "seeds producer '" + seed.producer() + "'; use human, agent:<id> or source:<name>");
                    }
                }
                BenchManifest.Seed seed = this.manifest.seed();
                if (seed == null) {
                    return;
                }
                if (!this.workflow) {
                    problem(at, "is benched with a seed, which only a workflow agent's board takes");
                    return;
                }
                if (seed.requirements() != null && !found.input().at(seed.requirements()).isString()) {
                    problem(at, "has no requirements text at " + seed.requirements() + ", where " + MANIFEST
                            + " seeds them from");
                }
                if (seed.draft() != null && !found.input().at(seed.draft()).isObject()) {
                    problem(at, "has no component draft at " + seed.draft() + ", where " + MANIFEST
                            + " seeds it from");
                }
                if (seed.facts() != null && !found.input().at(seed.facts()).isObject()) {
                    problem(at, "has no project facts at " + seed.facts() + ", where " + MANIFEST + " seeds them from");
                }
                JsonNode written = seed.written() == null ? null : found.input().at(seed.written());
                if (written != null && (!written.isArray() || written.isEmpty())) {
                    problem(at, "has no requirements this run wrote at " + seed.written() + ", where " + MANIFEST
                            + " seeds the checkout's catalog from");
                }
            }

            private void script(String at, AgentCase found) {
                JsonNode script = found.script();
                if (!found.hasScript()) {
                    return;
                }
                if (this.workflow) {
                    if (!script.isArray()) {
                        problem(at, "has a script that is not a list of turns");
                        return;
                    }
                    int index = 0;
                    for (JsonNode turn : script) {
                        turn(at, "script[" + index++ + "]", turn);
                    }
                    return;
                }
                if (!script.isObject()) {
                    problem(at, "has a script that is not an object of improvement agent to replies");
                    return;
                }
                for (Map.Entry<String, JsonNode> replies : script.properties()) {
                    if (!replies.getKey().startsWith("improvement.") || !Loader.this.agents.contains(replies.getKey())) {
                        problem(at, "scripts '" + replies.getKey() + "', which is not an improvement agent");
                    }
                    if (!replies.getValue().isArray()) {
                        problem(at, "scripts " + replies.getKey() + " with something other than a list of replies");
                    }
                }
            }

            private void turn(String at, String where, JsonNode turn) {
                if (!turn.isObject()) {
                    problem(at, "has " + where + " that is not an object");
                    return;
                }
                Set<String> unknown = new TreeSet<>();
                turn.propertyNames().forEach(name -> {
                    if (!AgentCases.TURN_KEYS.contains(name)) {
                        unknown.add(name);
                    }
                });
                if (!unknown.isEmpty()) {
                    problem(at, "has unknown keys " + unknown + " in " + where + "; use " + new TreeSet<>(
                            AgentCases.TURN_KEYS));
                }
                if (turn.has("reply") == turn.has("tool")) {
                    problem(at, "needs exactly one of reply or tool in " + where);
                }
                String agent = turn.path("agent").asString(this.pack.id().value());
                if (!Loader.this.agents.contains(agent)) {
                    problem(at, "routes " + where + " to '" + agent + "', which no pack defines");
                }
                if (turn.has("tool")) {
                    String tool = turn.path("tool").asString("");
                    if (!this.toolNames.contains(tool) && !SyntheticMcpServer.TOOLS.contains(tool)) {
                        problem(at, "calls tool '" + tool + "' in " + where + ", which " + this.pack.id()
                                + " does not have; it has " + this.toolNames + " and " + new TreeSet<>(
                                        SyntheticMcpServer.TOOLS));
                    }
                    if (turn.has("arguments") && !turn.path("arguments").isObject()) {
                        problem(at, "gives " + where + " arguments that are not an object");
                    }
                }
            }

            private void problem(String at, String problem) {
                Loader.this.problems.add(at + " " + problem);
            }
        }
    }

    private static List<String> concat(List<String> first, List<String> second) {
        List<String> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    static String firstLine(String message) {
        if (message == null) {
            return "";
        }
        int end = message.indexOf('\n');
        return end < 0 ? message : message.substring(0, end);
    }

    /** One bench folder as found on the classpath. */
    private static final class Folder {

        private Resource manifest;

        private final Map<String, Resource> cases = new TreeMap<>();
    }
}
