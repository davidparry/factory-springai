package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.davidparry.factory.specmcp.catalog.ProjectFiles;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.Words;
import com.davidparry.factory.specmcp.project.Recipe.Artifact;
import com.davidparry.factory.specmcp.project.Recipe.FileTemplate;
import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;
import com.davidparry.factory.specmcp.project.Signatures.Layout;

/**
 * A {@link Recipe} applied to one unit: the BOM imports and test dependencies its build lacks go into the
 * build file, the test task is switched to the JUnit Platform where the recipe asks, and the files the
 * recipe writes are rendered from their templates. An entry the build already declares and a file already
 * there are left as they are, and a properties file gains only the keys it lacks, so applying a recipe a
 * second time changes nothing.
 */
public final class TestSetup {

    private static final Pattern PACKAGE = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*(?:\\.[A-Za-z_$][A-Za-z0-9_$]*)*");

    private static final Pattern KEY = Pattern.compile("^\\s*([^#!=:\\s][^=:\\s]*)");

    private static final String SPRING = "spring";

    private static final String GLUE = "glue";

    private static final String JUNIT_PLATFORM = "junit-platform";

    private final ProjectTree tree;

    private final ProjectFiles files;

    /** The setup of units in the project at {@code root}, a real path. */
    public TestSetup(Path root) {
        this.tree = new ProjectTree(root, ProjectTree.Limits.DEFAULT);
        this.files = new ProjectFiles(root);
    }

    /**
     * Apply the recipe {@code id} to {@code unit}: with Spring support when {@code spring} is true, or when it
     * is not given and the unit uses Spring Boot, and with its step definitions in {@code glue}, by default
     * the base package with {@code .cucumber} appended.
     */
    public Map<String, Object> apply(Unit unit, String id, Boolean spring, String glue) {
        Ecosystem ecosystem = unit.ecosystem();
        Recipe recipe = Optional.of(id).filter(ecosystem.recipes()::contains).flatMap(Recipe::load)
            .orElseThrow(() -> new SpecException("No recipe '" + id + "' for unit " + unit.id() + ": its "
                    + ecosystem.id() + " build takes " + ecosystem.recipes()
                    + ". Call project_inspect to see which recipes close its gaps."));
        if (!unit.testable()) {
            throw new SpecException("Unit " + unit.id() + " is not one the factory sets up tests for: its code is in "
                    + unit.code().languages() + ", and the recipes write Java.");
        }
        Map<String, Object> options = options(unit, recipe, spring, glue);
        List<String> added = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        List<String> kept = new ArrayList<>();
        if ("maven-pom".equals(ecosystem.manifest().format())) {
            maven(unit, recipe, options, added, changed);
        }
        else {
            gradle(unit, recipe, options, added, changed);
        }
        Map<String, String> values = values(unit, options);
        for (FileTemplate file : recipe.files()) {
            if (wanted(file.when(), options)) {
                String path = render(file.path(), values);
                String content = render(Recipe.template(file.template()), values);
                Optional<String> existing = this.files.read(path);
                String result = existing.map(found -> "properties".equals(file.merge()) ? merge(found, content) : found)
                    .orElse(content);
                if (existing.isPresent() && existing.get().equals(result)) {
                    kept.add(path);
                }
                else {
                    this.files.write(path, result);
                    changed.add(path);
                }
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("recipe", recipe.id());
        body.put("options", options);
        body.put("added", added);
        body.put("changed", changed);
        body.put("kept", kept);
        body.put("nextStep", changed.isEmpty()
                ? "Nothing changed: unit " + unit.id() + " already has everything " + recipe.id() + " adds."
                : "Call project_inspect to confirm the gaps " + recipe.closes() + " are closed, then run_tests to "
                        + "prove the build still compiles and its tests still pass.");
        return body;
    }

    private void maven(Unit unit, Recipe recipe, Map<String, Object> options, List<String> added, List<String> changed) {
        String file = unit.build().file();
        String text = this.tree.read(file)
            .filter(found -> Xml.parse(found).filter(project -> "project".equals(project.getTagName())).isPresent())
            .orElseThrow(() -> new SpecException(file + " is not a well-formed Maven POM; fix it before setting up "
                    + "tests."));
        Declared declared = MavenPom.declared(this.tree, unit.dir(), unit.build().root());
        MavenEdit edit = new MavenEdit(text);
        for (Artifact bom : recipe.imports()) {
            if (applies(bom, options, unit) && !declares(declared, bom)) {
                edit.bom(bom.coordinate(), bom.version());
                added.add(bom.coordinate() + " " + bom.version() + " (import)");
            }
        }
        for (Artifact dependency : recipe.dependencies()) {
            if (applies(dependency, options, unit) && !declares(declared, dependency)) {
                edit.dependency(dependency.coordinate(), dependency.version(), dependency.scope());
                added.add(dependency.coordinate() + " (" + dependency.scope() + ")");
            }
        }
        write(file, text, edit.text(), changed);
    }

    private void gradle(Unit unit, Recipe recipe, Map<String, Object> options, List<String> added,
            List<String> changed) {
        String file = GradleBuild.script(this.tree, unit.dir());
        String text = this.tree.read(file).orElseThrow(() -> new SpecException("Unit " + unit.id()
                + " has no build script at " + file + " to add the test dependencies to."));
        Declared declared = GradleBuild.declared(this.tree, unit.dir(), unit.build().root(),
                unit.ecosystem().manifest().catalog());
        GradleEdit edit = new GradleEdit(text, file.endsWith(".kts"));
        for (Artifact bom : recipe.imports()) {
            if (applies(bom, options, unit) && !declares(declared, bom)) {
                edit.platform(bom.coordinate(), bom.version());
                added.add(bom.coordinate() + " " + bom.version() + " (platform)");
            }
        }
        for (Artifact dependency : recipe.dependencies()) {
            if (applies(dependency, options, unit) && !declares(declared, dependency)) {
                edit.dependency(dependency.configuration(), dependency.coordinate());
                added.add(dependency.coordinate() + " (" + dependency.configuration() + ")");
            }
        }
        if (recipe.tasks().contains(JUNIT_PLATFORM) && edit.junitPlatform()) {
            added.add("useJUnitPlatform()");
        }
        write(file, text, edit.text(), changed);
    }

    private void write(String file, String before, String after, List<String> changed) {
        if (!after.equals(before)) {
            this.files.write(file, after);
            changed.add(file);
        }
    }

    private static Map<String, Object> options(Unit unit, Recipe recipe, Boolean spring, String glue) {
        Set<String> takes = recipe.options().stream().map(Recipe.Option::name).collect(Collectors.toSet());
        Map<String, Object> options = new LinkedHashMap<>();
        if (takes.contains(SPRING)) {
            boolean on = spring == null ? unit.has("spring-boot") : spring;
            if (on && !unit.has("spring-boot")) {
                throw new SpecException("The spring option is for a Spring Boot unit, and unit " + unit.id()
                        + " declares no Spring Boot dependency.");
            }
            options.put(SPRING, on);
        }
        if (takes.contains(GLUE)) {
            String chosen = glue != null ? glue
                    : Optional.ofNullable(unit.code().basePackage()).map(base -> base + ".cucumber")
                        .orElseThrow(() -> new SpecException("Unit " + unit.id() + " has no base package yet, so "
                                + "options.glue must name the package its step definitions go in."));
            if (!PACKAGE.matcher(chosen).matches()) {
                throw new SpecException("options.glue \"" + chosen + "\" is not a Java package name.");
            }
            options.put(GLUE, chosen);
        }
        return options;
    }

    private static boolean wanted(String when, Map<String, Object> options) {
        return when == null || Boolean.TRUE.equals(options.get(when));
    }

    private static boolean applies(Artifact artifact, Map<String, Object> options, Unit unit) {
        return wanted(artifact.when(), options) && (artifact.unless() == null || !unit.has(artifact.unless()));
    }

    private static boolean declares(Declared declared, Artifact artifact) {
        return declared.dependencies().stream()
            .anyMatch(dependency -> dependency.coordinate().equalsIgnoreCase(artifact.coordinate()));
    }

    private static Map<String, String> values(Unit unit, Map<String, Object> options) {
        Layout layout = unit.ecosystem().layout();
        String resources = unit.paths().testResources().getFirst();
        String features = unit.paths().features();
        String location = features.startsWith(resources + "/") ? features.substring(resources.length() + 1)
                : layout.features().substring(layout.testResources().getFirst().length() + 1);
        String glue = (String) options.getOrDefault(GLUE, "");
        Map<String, String> values = new LinkedHashMap<>();
        values.put("testRoot", unit.paths().tests().stream().filter(path -> path.endsWith("java")).findFirst()
            .orElse(ProjectTree.join(unit.dir(), layout.tests().getFirst())));
        values.put("testResources", resources);
        values.put("gluePackage", glue);
        values.put("gluePath", glue.replace('.', '/'));
        values.put("featuresPackage", location.replace('/', '.'));
        values.put("featuresPath", ".".equals(unit.dir()) ? features : features.substring(unit.dir().length() + 1));
        return values;
    }

    private static String render(String template, Map<String, String> values) {
        String rendered = template;
        for (Map.Entry<String, String> value : values.entrySet()) {
            rendered = rendered.replace("{" + value.getKey() + "}", value.getValue());
        }
        return rendered;
    }

    private static String merge(String existing, String template) {
        Set<String> keys = Words.lines(existing).stream().map(TestSetup::key).flatMap(Optional::stream)
            .collect(Collectors.toSet());
        List<String> missing = Words.lines(template).stream()
            .filter(line -> key(line).filter(name -> !keys.contains(name)).isPresent()).toList();
        if (missing.isEmpty()) {
            return existing;
        }
        String base = existing.isEmpty() || existing.endsWith("\n") ? existing : existing + "\n";
        return base + String.join("\n", missing) + "\n";
    }

    private static Optional<String> key(String line) {
        Matcher key = KEY.matcher(line);
        return key.find() ? Optional.of(key.group(1)) : Optional.empty();
    }
}
