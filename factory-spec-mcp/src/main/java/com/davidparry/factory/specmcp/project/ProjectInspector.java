package com.davidparry.factory.specmcp.project;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;
import com.davidparry.factory.specmcp.project.Signatures.Framework;
import com.davidparry.factory.specmcp.project.Signatures.Layout;
import com.davidparry.factory.specmcp.project.Signatures.Runner;
import com.davidparry.factory.specmcp.project.Signatures.VersionSource;
import com.davidparry.factory.specmcp.project.SourceScan.Hit;

/**
 * Reads a project through the {@link Signatures} alone, starting nothing: which directories are units of
 * which build system, what each declares, which test frameworks it has and whether the build runs them,
 * and whether this host could run its tests. A directory holding a marker file is a unit unless a unit of
 * the same build system above it exists and does not list it as a module, which keeps a test fixture or a
 * vendored project out; a unit that only aggregates others is a build root but not a unit.
 */
public final class ProjectInspector {

    private static final Pattern BRANCH = Pattern.compile("^ref: refs/heads/(\\S+)");

    private final Path root;

    private final Signatures signatures;

    private final RunSettings settings;

    private final ProjectTree.Limits limits;

    private final Map<String, Optional<Recipe>> recipes = new LinkedHashMap<>();

    /** The inspector of the project at {@code root}, a real path, judging runs by {@code settings}. */
    public ProjectInspector(Path root, RunSettings settings) {
        this(root, Signatures.load(), settings, ProjectTree.Limits.DEFAULT);
    }

    ProjectInspector(Path root, Signatures signatures, RunSettings settings, ProjectTree.Limits limits) {
        this.root = root;
        this.signatures = signatures;
        this.settings = settings;
        this.limits = limits;
    }

    /** A build found at a directory, a unit or an aggregator, and the modules it lists. */
    private record Owner(String dir, Ecosystem ecosystem, String buildRoot, List<String> modules) {

        boolean above(String other) {
            return ".".equals(this.dir) || other.startsWith(this.dir + "/");
        }

        boolean lists(String other) {
            return this.modules.stream()
                .anyMatch(module -> ProjectTree.matches(Path.of(ProjectTree.join(this.dir, module)).normalize().toString(),
                        other));
        }
    }

    /** Everything found at the root. */
    public Inspection inspect() {
        ProjectTree tree = new ProjectTree(this.root, this.limits);
        ToolPath tools = new ToolPath(this.settings.environment());
        List<Owner> owners = new ArrayList<>();
        List<Unit> units = new ArrayList<>();
        Set<String> read = new TreeSet<>();
        for (String dir : tree.directories()) {
            List<String> files = tree.files(dir);
            for (Ecosystem ecosystem : this.signatures.ecosystems()) {
                Optional<String> marker = files.stream()
                    .filter(name -> ecosystem.markers().stream().anyMatch(glob -> ProjectTree.matches(glob, name)))
                    .findFirst();
                List<Owner> above = owners.stream()
                    .filter(owner -> owner.ecosystem().equals(ecosystem) && owner.above(dir)).toList();
                Optional<Owner> lister = above.stream().filter(owner -> owner.lists(dir)).findFirst();
                if (marker.isPresent() && (above.isEmpty() || lister.isPresent())) {
                    String buildRoot = lister.map(Owner::buildRoot).orElse(dir);
                    Declared declared = Manifests.declared(tree, ecosystem, dir, buildRoot);
                    read.addAll(declared.files());
                    owners.add(new Owner(dir, ecosystem, buildRoot, declared.modules()));
                    if (!declared.aggregator()) {
                        boolean taken = units.stream().anyMatch(unit -> unit.dir().equals(dir));
                        String id = taken ? dir + "@" + ecosystem.id() : dir;
                        units.add(unit(tree, tools, id, dir, ProjectTree.join(dir, marker.get()), ecosystem, buildRoot,
                                declared));
                    }
                }
            }
        }
        String head = tree.read(".git/HEAD").orElse("");
        Matcher branch = BRANCH.matcher(head);
        return new Inspection(this.root.toString(), fingerprint(tree, read),
                tree.isDirectory(".git") || tree.isFile(".git"), branch.find() ? branch.group(1) : null, units);
    }

    private Unit unit(ProjectTree tree, ToolPath tools, String id, String dir, String buildFile, Ecosystem ecosystem,
            String buildRoot, Declared declared) {
        Layout layout = ecosystem.layout();
        List<String> production = present(tree, dir, layout.production());
        List<String> tests = present(tree, dir, layout.tests());
        tests.removeAll(production);
        List<String> testResources = present(tree, dir, layout.testResources());
        Set<String> literals = new LinkedHashSet<>(layout.entryPoints());
        List<String> captures = new ArrayList<>();
        ecosystem.frameworks().forEach(framework -> {
            literals.addAll(framework.sources());
            framework.runners().forEach(runner -> literals.addAll(runner.sources()));
            captures.addAll(framework.glue());
            captures.addAll(framework.features());
        });
        SourceScan scan = new SourceScan(tree, ecosystem.extensions(), layout.packageDeclaration(), literals, captures);
        production.forEach(path -> scan.scan(tree.sources(path, ecosystem.extensions().keySet()), true));
        tests.forEach(path -> scan.scan(tree.sources(path, ecosystem.extensions().keySet()), false));
        ecosystem.frameworks().forEach(framework -> framework.settings().forEach(name -> testResources
            .forEach(resources -> scan.captureFile(ProjectTree.join(resources, name)))));
        List<String> entryPoints = layout.entryPoints().stream().map(scan::hit).flatMap(Optional::stream)
            .filter(Hit::production).map(Hit::type).distinct().toList();
        String basePackage = entryPoints.stream().filter(type -> type.contains(".")).findFirst()
            .map(type -> type.substring(0, type.lastIndexOf('.'))).or(scan::commonPackage).orElse(null);
        List<Unit.Found> found = new ArrayList<>();
        ecosystem.frameworks().forEach(framework -> found(tree, dir, declared, scan, framework).ifPresent(found::add));
        List<String> gaps = new ArrayList<>();
        gaps(ecosystem, found, "unit", Unit.UNIT_MISSING, Unit.UNIT_NOT_WIRED).ifPresent(gaps::add);
        gaps(ecosystem, found, "bdd", Unit.BDD_MISSING, Unit.BDD_NOT_WIRED).ifPresent(gaps::add);
        List<String> offered = ecosystem.recipes().stream()
            .filter(recipe -> recipe(recipe).filter(loaded -> loaded.closes().stream().anyMatch(gaps::contains)).isPresent())
            .toList();
        List<String> languages = scan.languages();
        Unit.Code code = new Unit.Code(languages, languageVersion(tree, dir, buildRoot, buildFile, ecosystem, declared),
                basePackage, entryPoints, scan.productionTypes(), scan.testTypes(), scan.productionFiles(),
                scan.testFiles());
        String glue = captured(scan, ecosystem, Framework::glue).orElse(null);
        String features = captured(scan, ecosystem, Framework::features)
            .map(location -> location.contains("/") ? location : location.replace('.', '/'))
            .map(location -> ProjectTree.join(first(testResources, dir, layout.testResources()), location))
            .orElse(ProjectTree.join(dir, layout.features()));
        Unit.Paths paths = new Unit.Paths(orConvention(production, dir, layout.production()),
                orConvention(tests, dir, layout.tests()), orConvention(testResources, dir, layout.testResources()),
                features, glue);
        boolean testable = ecosystem.testable() && (languages.isEmpty() || languages.contains("java"));
        return new Unit(id, dir, ecosystem, build(tree, tools, ecosystem, buildFile, buildRoot), code, found, paths,
                gaps, offered, testable);
    }

    private Optional<Unit.Found> found(ProjectTree tree, String dir, Declared declared, SourceScan scan,
            Framework framework) {
        Set<String> evidence = new LinkedHashSet<>(dependencies(declared, framework.dependencies()));
        framework.files().stream().map(file -> ProjectTree.join(dir, file))
            .filter(path -> tree.isFile(path) || tree.isDirectory(path)).forEach(path -> evidence.add("file " + path));
        evidence.addAll(sources(scan, framework.sources()));
        evidence.addAll(build(declared, framework.build()));
        if (evidence.isEmpty()) {
            return Optional.empty();
        }
        boolean wired = framework.runners().isEmpty();
        for (Runner runner : framework.runners()) {
            List<String> dependencies = dependencies(declared, runner.dependencies());
            List<String> sources = sources(scan, runner.sources());
            List<String> build = build(declared, runner.build());
            if (satisfied(runner.dependencies(), dependencies) && satisfied(runner.sources(), sources)
                    && satisfied(runner.build(), build)) {
                wired = true;
                evidence.addAll(dependencies);
                evidence.addAll(sources);
                evidence.addAll(build);
            }
        }
        return Optional.of(new Unit.Found(framework.id(), framework.kind(), wired, List.copyOf(evidence)));
    }

    private static boolean satisfied(List<String> wanted, List<String> found) {
        return wanted.isEmpty() || !found.isEmpty();
    }

    private static List<String> dependencies(Declared declared, List<String> patterns) {
        return declared.dependencies().stream()
            .filter(dependency -> patterns.stream().anyMatch(dependency::matches)).map(Dependency::evidence).distinct()
            .toList();
    }

    private static List<String> sources(SourceScan scan, List<String> literals) {
        return literals.stream()
            .flatMap(literal -> scan.hit(literal).map(hit -> "source " + hit.path() + ": " + literal).stream())
            .toList();
    }

    private static List<String> build(Declared declared, List<String> literals) {
        return literals.stream().filter(declared.buildText()::contains)
            .map(literal -> "build " + declared.files().getFirst() + ": " + literal).toList();
    }

    private static Optional<String> gaps(Ecosystem ecosystem, List<Unit.Found> found, String kind, String missing,
            String notWired) {
        if (ecosystem.frameworks().stream().noneMatch(framework -> framework.kind().equals(kind))) {
            return Optional.empty();
        }
        List<Unit.Found> ofKind = found.stream().filter(framework -> framework.kind().equals(kind)).toList();
        if (ofKind.isEmpty()) {
            return Optional.of(missing);
        }
        return ofKind.stream().anyMatch(Unit.Found::wired) ? Optional.empty() : Optional.of(notWired);
    }

    private Optional<Recipe> recipe(String id) {
        return this.recipes.computeIfAbsent(id, Recipe::load);
    }

    private static Optional<String> captured(SourceScan scan, Ecosystem ecosystem,
            Function<Framework, List<String>> patterns) {
        return ecosystem.frameworks().stream().flatMap(framework -> patterns.apply(framework).stream())
            .flatMap(pattern -> scan.captured(pattern).stream()).findFirst();
    }

    private static String languageVersion(ProjectTree tree, String dir, String buildRoot, String buildFile,
            Ecosystem ecosystem, Declared declared) {
        for (VersionSource source : ecosystem.languageVersion()) {
            Optional<String> version = source.property() != null
                    ? Optional.ofNullable(MavenPom.resolve(declared.properties().get(source.property()),
                            declared.properties()))
                    : versionFile(tree, dir, buildRoot, buildFile, source);
            if (version.isPresent()) {
                return version.get();
            }
        }
        return null;
    }

    private static Optional<String> versionFile(ProjectTree tree, String dir, String buildRoot, String buildFile,
            VersionSource source) {
        Pattern pattern = Pattern.compile(source.pattern(), Pattern.MULTILINE);
        Stream<String> files = "{build}".equals(source.file()) ? Stream.of(buildFile)
                : Stream.of(dir, buildRoot).distinct().flatMap(at -> tree.files(at).stream()
                    .filter(name -> ProjectTree.matches(source.file(), name)).map(name -> ProjectTree.join(at, name)));
        return files.flatMap(file -> tree.read(file).stream()).map(pattern::matcher).filter(Matcher::find)
            .map(matcher -> matcher.group(1)).findFirst();
    }

    private Unit.Build build(ProjectTree tree, ToolPath tools, Ecosystem ecosystem, String buildFile,
            String buildRoot) {
        List<String> missing = new ArrayList<>();
        if (ecosystem.run() == null) {
            missing.add("this release runs no " + ecosystem.id() + " tests");
        }
        if (!this.settings.enabled()) {
            missing.add("test runs are off on this host");
        }
        String launcher = null;
        Path executable = null;
        if (ecosystem.wrapper() != null && tree.isFile(ProjectTree.join(buildRoot, ecosystem.wrapper()))) {
            Path wrapper = this.root.resolve(ProjectTree.join(buildRoot, ecosystem.wrapper()));
            if (ToolPath.executable(wrapper)) {
                launcher = ProjectTree.join(buildRoot, ecosystem.wrapper());
                executable = wrapper;
            }
            else {
                missing.add(ProjectTree.join(buildRoot, ecosystem.wrapper()) + " is not executable");
            }
        }
        if (executable == null) {
            if (this.settings.docker()) {
                launcher = ecosystem.tool();
                executable = Path.of(ecosystem.tool());
            }
            else {
                Optional<Path> tool = tools.find(ecosystem.tool());
                if (tool.isPresent()) {
                    launcher = ecosystem.tool();
                    executable = tool.get();
                }
                else {
                    missing.add(ecosystem.tool() + " is not on the PATH");
                }
            }
        }
        if (this.settings.docker()) {
            if (tools.find("docker").isEmpty()) {
                missing.add("docker is not on the PATH");
            }
        }
        else {
            ecosystem.requires().stream().filter(name -> tools.find(name).isEmpty())
                .forEach(name -> missing.add(name + " is not on the PATH or in JAVA_HOME"));
        }
        return new Unit.Build(buildFile, buildRoot, launcher, executable == null ? null : executable.toString(),
                missing);
    }

    private static List<String> present(ProjectTree tree, String dir, List<String> paths) {
        return new ArrayList<>(paths.stream().map(path -> ProjectTree.join(dir, path)).filter(tree::isDirectory)
            .distinct().toList());
    }

    private static List<String> orConvention(List<String> present, String dir, List<String> conventional) {
        return present.isEmpty() ? conventional.stream().limit(1).map(path -> ProjectTree.join(dir, path)).toList()
                : present;
    }

    private static String first(List<String> present, String dir, List<String> conventional) {
        return orConvention(present, dir, conventional).stream().findFirst().orElse(dir);
    }

    private static String fingerprint(ProjectTree tree, Collection<String> files) {
        long hash = 0xcbf29ce484222325L;
        for (String file : files) {
            String part = file + "\n" + tree.read(file).orElse("") + "\n";
            for (byte value : part.getBytes(StandardCharsets.UTF_8)) {
                hash ^= value & 0xff;
                hash *= 0x100000001b3L;
            }
        }
        return HexFormat.of().toHexDigits(hash);
    }
}
