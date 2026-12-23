# Signatures

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Signatures.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Signatures.java).

## The type

What tells one build system and its test frameworks apart, read from `project/signatures.json`: per ecosystem the marker files, the wrapper and tool, what the tool needs on the host, where the language version is written, the layout, each framework with its evidence, the test command and its reports, and the setup recipes it offers. The inspector reads a project through these definitions alone, so teaching it another ecosystem is a change to the data, not to the code. An ecosystem without `run` or `recipes` is detected and reported but never set up or run.

Public surface:

- `Signatures(List<Ecosystem> ecosystems)`
- `static Signatures load()`: The definitions the server was built with.
- `Optional<Ecosystem> ecosystem(String id)`: The ecosystem with `id`.

Nested record `Signatures.Ecosystem`: One build system.

- `Ecosystem(String id, List<String> languages, Map<String, String> extensions, List<String> markers, String wrapper, String tool, List<String> requires, Manifest manifest, String modules, List<VersionSource> languageVersion, Layout layout, List<Framework> frameworks, Run run, List<String> recipes)`
- `boolean testable()`: Whether the factory can set this ecosystem up and run its tests.

Nested record `Signatures.Manifest`: Where a unit's dependencies are declared: `maven-pom`, `gradle` (with its version catalog), `package-json` (the named sections), or `pattern`, each regular expression's first group naming one dependency in the listed files.

- `Manifest(String format, List<String> files, List<String> patterns, List<String> sections, String catalog)`

Nested record `Signatures.VersionSource`: One place a language version is written: a Maven property, or a file and a pattern whose first group is the version.

- `VersionSource(String property, String file, String pattern)`

Nested record `Signatures.Layout`: Where a unit keeps its production code, tests, test resources and features, relative to the unit; the text that marks a source as an entry point; and the pattern whose first group is the package a source declares, where the language has packages, so a type is named by its package and file name.

- `Layout(List<String> production, List<String> tests, List<String> testResources, String features, List<String> entryPoints, String packageDeclaration)`

Nested record `Signatures.Framework`: One test framework or platform, of kind `unit`, `bdd` or `platform`, present when any of its evidence is found: a dependency, a file, text in a source, or text in the build file.

- `Framework(String id, String kind, List<String> dependencies, List<String> files, List<String> sources, List<String> build, List<Runner> runners, List<String> glue, List<String> features, List<String> settings, String steps, String parameterTypes)`

Nested record `Signatures.Runner`: What makes a framework run in the build: each listed kind of evidence must be found once.

- `Runner(List<String> dependencies, List<String> sources, List<String> build)`

Nested record `Signatures.Run`: How the tests and verification run: the commands at the build root, with `{launcher}` for the wrapper or tool and `{module}` for the arguments that pick a unit below the root, with `{module}` in those standing for the unit's directory; where the JUnit XML reports land, relative to the unit (including additional verification suites); and the output that says the build did not compile.

- `Run(List<String> test, List<String> verify, List<String> module, List<String> reports, List<String> verifyReports, List<String> compileFailures)`

## Training

1. What is `Signatures` responsible for?
2. Which methods does `Signatures` expose?
3. What does the test `everyEcosystemIsDefinedAndOnlyMavenAndGradleCanBeSetUpAndRun` cover?

### Answers

1. What tells one build system and its test frameworks apart, read from `project/signatures.json`: per ecosystem the marker files, the wrapper and tool, what the tool needs on the host, where the language version is written, the layout, each framework with its evidence, the test command and its reports, and the setup recipes it offers.
2. `load`, `ecosystem`.
3. `everyEcosystemIsDefinedAndOnlyMavenAndGradleCanBeSetUpAndRun` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SignaturesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SignaturesTest.java) is the first test of `Signatures`. It exercises the behavior named by that method: every ecosystem is defined and only maven and gradle can be set up and run. Other tests in that file: `eachEcosystemNamesAUnitAndABddFramework`, `everyOfferedRecipeExistsForItsEcosystemAndItsTemplatesToo`, `theVersionsComeFromTheFactorysOwnPins`, `whatTheDataLeavesOutReadsAsEmpty`.
