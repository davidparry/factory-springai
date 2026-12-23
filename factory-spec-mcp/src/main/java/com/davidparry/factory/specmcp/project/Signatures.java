package com.davidparry.factory.specmcp.project;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What tells one build system and its test frameworks apart, read from {@code project/signatures.json}: per
 * ecosystem the marker files, the wrapper and tool, what the tool needs on the host, where the language
 * version is written, the layout, each framework with its evidence, the test command and its reports, and
 * the setup recipes it offers. The inspector reads a project through these definitions alone, so teaching
 * it another ecosystem is a change to the data, not to the code. An ecosystem without {@code run} or
 * {@code recipes} is detected and reported but never set up or run.
 */
public record Signatures(List<Ecosystem> ecosystems) {

    static final String RESOURCE = "/project/signatures.json";

    public Signatures {
        ecosystems = Lists.of(ecosystems);
    }

    /** The definitions the server was built with. */
    public static Signatures load() {
        return Resources.json(RESOURCE, Signatures.class);
    }

    /** The ecosystem with {@code id}. */
    public Optional<Ecosystem> ecosystem(String id) {
        return this.ecosystems.stream().filter(ecosystem -> ecosystem.id().equals(id)).findFirst();
    }

    /**
     * One build system. {@code markers} name the files that say a directory is one of its units, a
     * {@code *} matching any run of characters in a file name; {@code extensions} map a source file's
     * extension to its language.
     */
    public record Ecosystem(String id, List<String> languages, Map<String, String> extensions, List<String> markers,
            String wrapper, String tool, List<String> requires, Manifest manifest, String modules,
            List<VersionSource> languageVersion, Layout layout, List<Framework> frameworks, Run run,
            List<String> recipes) {

        public Ecosystem {
            languages = Lists.of(languages);
            extensions = Lists.of(extensions);
            markers = Lists.of(markers);
            requires = Lists.of(requires);
            languageVersion = Lists.of(languageVersion);
            frameworks = Lists.of(frameworks);
            recipes = Lists.of(recipes);
        }

        /** Whether the factory can set this ecosystem up and run its tests. */
        public boolean testable() {
            return this.run != null && !this.recipes.isEmpty();
        }
    }

    /**
     * Where a unit's dependencies are declared: {@code maven-pom}, {@code gradle} (with its version catalog),
     * {@code package-json} (the named sections), or {@code pattern}, each regular expression's first group
     * naming one dependency in the listed files.
     */
    public record Manifest(String format, List<String> files, List<String> patterns, List<String> sections,
            String catalog) {

        public Manifest {
            files = Lists.of(files);
            patterns = Lists.of(patterns);
            sections = Lists.of(sections);
        }
    }

    /** One place a language version is written: a Maven property, or a file and a pattern whose first group is the version. */
    public record VersionSource(String property, String file, String pattern) {
    }

    /**
     * Where a unit keeps its production code, tests, test resources and features, relative to the unit; the
     * text that marks a source as an entry point; and the pattern whose first group is the package a source
     * declares, where the language has packages, so a type is named by its package and file name.
     */
    public record Layout(List<String> production, List<String> tests, List<String> testResources, String features,
            List<String> entryPoints, String packageDeclaration) {

        public Layout {
            production = Lists.of(production);
            tests = Lists.of(tests);
            testResources = Lists.of(testResources);
            entryPoints = Lists.of(entryPoints);
        }
    }

    /**
     * One test framework or platform, of kind {@code unit}, {@code bdd} or {@code platform}, present when any
     * of its evidence is found: a dependency, a file, text in a source, or text in the build file. A
     * framework with {@code runners} is wired only when one runner's evidence is all found. {@code glue} and
     * {@code features} are patterns whose first group is where the step definitions and the feature files
     * are, searched in the test sources and in the {@code settings} files of the test resources;
     * {@code steps} and {@code parameterTypes} find the step definitions and custom parameter types.
     */
    public record Framework(String id, String kind, List<String> dependencies, List<String> files,
            List<String> sources, List<String> build, List<Runner> runners, List<String> glue,
            List<String> features, List<String> settings, String steps, String parameterTypes) {

        public Framework {
            dependencies = Lists.of(dependencies);
            files = Lists.of(files);
            sources = Lists.of(sources);
            build = Lists.of(build);
            runners = Lists.of(runners);
            glue = Lists.of(glue);
            features = Lists.of(features);
            settings = Lists.of(settings);
        }
    }

    /** What makes a framework run in the build: each listed kind of evidence must be found once. */
    public record Runner(List<String> dependencies, List<String> sources, List<String> build) {

        public Runner {
            dependencies = Lists.of(dependencies);
            sources = Lists.of(sources);
            build = Lists.of(build);
        }
    }

    /**
     * How the tests and verification run: the commands at the build root, with {@code {launcher}} for the
     * wrapper or tool and {@code {module}} for the arguments that pick a unit below the root, with
     * {@code {module}} in those standing for the unit's directory; where the JUnit XML reports land, relative
     * to the unit (including additional verification suites); and the output that says the build did not compile.
     */
    public record Run(List<String> test, List<String> verify, List<String> module, List<String> reports,
            List<String> verifyReports, List<String> compileFailures) {

        public Run {
            test = Lists.of(test);
            verify = Lists.of(verify);
            module = Lists.of(module);
            reports = Lists.of(reports);
            verifyReports = Lists.of(verifyReports);
            compileFailures = Lists.of(compileFailures);
        }
    }
}
