package com.davidparry.factory.specmcp.project;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;

/**
 * One buildable unit of a project, a Maven module or a Gradle project for instance, as the inspector found
 * it: where it is and how it builds, its code, which test frameworks it has and whether each is wired into
 * the build, where its tests and features go, what is missing for tests to run, and the recipes that would
 * close each gap. Every path is relative to the project root.
 */
public record Unit(String id, String dir, Ecosystem ecosystem, Build build, Code code, List<Found> frameworks,
        Paths paths, List<String> gaps, List<String> recipes, boolean testable) {

    /** No unit-test framework is declared. */
    public static final String UNIT_MISSING = "unit-missing";

    /** A unit-test framework is declared but nothing in the build runs it. */
    public static final String UNIT_NOT_WIRED = "unit-not-wired";

    /** No Cucumber framework is declared. */
    public static final String BDD_MISSING = "bdd-missing";

    /** A Cucumber framework is declared but nothing in the build runs it. */
    public static final String BDD_NOT_WIRED = "bdd-not-wired";

    public Unit {
        frameworks = List.copyOf(frameworks);
        gaps = List.copyOf(gaps);
        recipes = List.copyOf(recipes);
    }

    /**
     * How the unit builds: its build file, the directory a build runs in, the wrapper or tool that runs it
     * as shown and as the absolute path started, and what this host lacks to run its tests.
     */
    public record Build(String file, String root, String launcher, String executable, List<String> missing) {

        public Build {
            missing = List.copyOf(missing);
        }

        /** Whether this host can run the unit's tests. */
        public boolean runnable() {
            return this.missing.isEmpty();
        }
    }

    /**
     * The unit's code: its languages, the language version it targets, its base package, its entry points,
     * and the first of its production and test types with how many sources of each there are.
     */
    public record Code(List<String> languages, String languageVersion, String basePackage, List<String> entryPoints,
            List<String> productionTypes, List<String> testTypes, int productionFiles, int testFiles) {

        public Code {
            languages = List.copyOf(languages);
            entryPoints = List.copyOf(entryPoints);
            productionTypes = List.copyOf(productionTypes);
            testTypes = List.copyOf(testTypes);
        }
    }

    /** One framework or platform found in the unit, whether the build runs it, and the evidence for both. */
    public record Found(String id, String kind, boolean wired, List<String> evidence) {

        public Found {
            evidence = List.copyOf(evidence);
        }

        Map<String, Object> tree() {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("id", this.id);
            body.put("wired", this.wired);
            body.put("evidence", this.evidence);
            return body;
        }
    }

    /** Where the unit's code, tests, test resources and feature files are, and the package its step definitions are in. */
    public record Paths(List<String> production, List<String> tests, List<String> testResources, String features,
            String glue) {

        public Paths {
            production = List.copyOf(production);
            tests = List.copyOf(tests);
            testResources = List.copyOf(testResources);
        }
    }

    /** Whether a framework of {@code id} was found in the unit. */
    public boolean has(String id) {
        return this.frameworks.stream().anyMatch(found -> found.id().equals(id));
    }

    /** The unit as {@code project_inspect} reports it. */
    public Map<String, Object> tree() {
        Map<String, Object> build = new LinkedHashMap<>();
        build.put("file", this.build.file());
        build.put("root", this.build.root());
        build.put("launcher", this.build.launcher());
        build.put("runnable", this.build.runnable());
        build.put("missing", this.build.missing());
        Map<String, Object> types = new LinkedHashMap<>();
        types.put("production", this.code.productionTypes());
        types.put("productionFiles", this.code.productionFiles());
        types.put("tests", this.code.testTypes());
        types.put("testFiles", this.code.testFiles());
        Map<String, Object> frameworks = new LinkedHashMap<>();
        for (String kind : List.of("unit", "bdd", "platform")) {
            frameworks.put(kind, this.frameworks.stream().filter(found -> found.kind().equals(kind)).map(Found::tree)
                .toList());
        }
        Map<String, Object> layout = new LinkedHashMap<>();
        layout.put("production", this.paths.production());
        layout.put("tests", this.paths.tests());
        layout.put("testResources", this.paths.testResources());
        layout.put("features", this.paths.features());
        layout.put("glue", this.paths.glue());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", this.id);
        body.put("ecosystem", this.ecosystem.id());
        body.put("languages", this.code.languages());
        body.put("languageVersion", this.code.languageVersion());
        body.put("build", build);
        body.put("basePackage", this.code.basePackage());
        body.put("entryPoints", this.code.entryPoints());
        body.put("types", types);
        body.put("frameworks", frameworks);
        body.put("layout", layout);
        body.put("gaps", this.gaps);
        body.put("recipes", this.recipes);
        body.put("testable", this.testable);
        return body;
    }
}
