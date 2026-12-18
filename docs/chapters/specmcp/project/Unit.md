# Unit

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Unit.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Unit.java).

## The type

One buildable unit of a project, a Maven module or a Gradle project for instance, as the inspector found it: where it is and how it builds, its code, which test frameworks it has and whether each is wired into the build, where its tests and features go, what is missing for tests to run, and the recipes that would close each gap. Every path is relative to the project root.

Public surface:

- `Unit(String id, String dir, Ecosystem ecosystem, Build build, Code code, List<Found> frameworks, Paths paths, List<String> gaps, List<String> recipes, boolean testable)`
- `String UNIT_MISSING = "unit-missing"`: No unit-test framework is declared.
- `String UNIT_NOT_WIRED = "unit-not-wired"`: A unit-test framework is declared but nothing in the build runs it.
- `String BDD_MISSING = "bdd-missing"`: No Cucumber framework is declared.
- `String BDD_NOT_WIRED = "bdd-not-wired"`: A Cucumber framework is declared but nothing in the build runs it.
- `boolean has(String id)`: Whether a framework of `id` was found in the unit.
- `Map<String, Object> tree()`: The unit as `project_inspect` reports it.

Nested record `Unit.Build`: How the unit builds: its build file, the directory a build runs in, the wrapper or tool that runs it as shown and as the absolute path started, and what this host lacks to run its tests.

- `Build(String file, String root, String launcher, String executable, List<String> missing)`
- `boolean runnable()`: Whether this host can run the unit's tests.

Nested record `Unit.Code`: The unit's code: its languages, the language version it targets, its base package, its entry points, and the first of its production and test types with how many sources of each there are.

- `Code(List<String> languages, String languageVersion, String basePackage, List<String> entryPoints, List<String> productionTypes, List<String> testTypes, int productionFiles, int testFiles)`

Nested record `Unit.Found`: One framework or platform found in the unit, whether the build runs it, and the evidence for both.

- `Found(String id, String kind, boolean wired, List<String> evidence)`

Nested record `Unit.Paths`: Where the unit's code, tests, test resources and feature files are, and the package its step definitions are in.

- `Paths(List<String> production, List<String> tests, List<String> testResources, String features, String glue)`

## Training

1. What is `Unit` responsible for?
2. Which methods does `Unit` expose?
3. Which project types use `Unit`?

### Answers

1. One buildable unit of a project, a Maven module or a Gradle project for instance, as the inspector found it: where it is and how it builds, its code, which test frameworks it has and whether each is wired into the build, where its tests and features go, what is missing for tests to run, and the recipes that would close each gap.
2. `has`, `tree`.
3. [Inspection](Inspection.md), [MemberStubs](MemberStubs.md), [ProjectInspector](ProjectInspector.md), [ProjectReads](../tools/ProjectReads.md), [ProjectWrites](../tools/ProjectWrites.md), [SourceOutline](SourceOutline.md), [SourceReader](SourceReader.md), [StepMatcher](StepMatcher.md) and 4 more.
