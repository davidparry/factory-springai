# GradleBuild

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/GradleBuild.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/GradleBuild.java).

## The type

A Gradle build read as text, since evaluating a script would mean running the build: the dependencies a script declares in string, map and version-catalog notation, and the projects its settings include. A catalog alias resolves through the build root's version catalog, a bundle to every library it names. A module also reads the dependencies the root script declares, which is how `subprojects` shares them.

Package-private and protected members:

- `static String script(ProjectTree tree, String dir)`: The build script in `dir`: `build.gradle.kts` when there is one, else `build.gradle`.
- `static String settings(ProjectTree tree, String root)`: The settings file at the build root `root`, Kotlin first; it may not exist.
- `static Declared declared(ProjectTree tree, String dir, String root, String catalog)`: What the unit at `dir` declares, in the build rooted at `root` with its catalog at `catalog`.
- `static List<Dependency> dependencies(String script, Catalog catalog)`: The dependencies `script` declares, catalog aliases resolved through `catalog`.
- `static List<String> includes(String settings)`: The project directories `settings` includes: `':app:core'` is `app/core`.
- `static Catalog catalog(String toml)`: The libraries and bundles of a version catalog; a section it does not use is ignored.

## Training

1. What is `GradleBuild` responsible for?
2. Which package-private or protected methods does `GradleBuild` declare?
3. What does the test `theCatalogResolvesLibrariesAndBundlesByTheirNormalizedAlias` cover?

### Answers

1. A Gradle build read as text, since evaluating a script would mean running the build: the dependencies a script declares in string, map and version-catalog notation, and the projects its settings include.
2. `script`, `settings`, `declared`, `dependencies`, `includes`, `catalog`.
3. `theCatalogResolvesLibrariesAndBundlesByTheirNormalizedAlias` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/GradleBuildTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/GradleBuildTest.java) is the first test of `GradleBuild`. It exercises the behavior named by that method: the catalog resolves libraries and bundles by their normalized alias. Other tests in that file: `dependenciesAreReadInEveryNotation`, `settingsIncludeProjectsAsDirectories`, `theRootReadsItsSettingsAndCatalogAndAModuleReadsTheRootScriptToo`, `aStandaloneBuildHasNoSettingsCatalogOrModules`.
