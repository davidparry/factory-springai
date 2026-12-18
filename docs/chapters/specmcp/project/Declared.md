# Declared

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Declared.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Declared.java).

## The type

What a unit's build files declare: its dependencies, the modules it lists, the text build evidence is searched in, the files that were read, which make up the project's fingerprint, whether the unit only aggregates others and holds no code of its own, and the build properties a language version may be in.

Public surface:

- `Declared(List<Dependency> dependencies, List<String> modules, String buildText, List<String> files, boolean aggregator, Map<String, String> properties)`

## Training

1. What is `Declared` responsible for?
2. How is a `Declared` constructed?
3. Which project types use `Declared`?

### Answers

1. What a unit's build files declare: its dependencies, the modules it lists, the text build evidence is searched in, the files that were read, which make up the project's fingerprint, whether the unit only aggregates others and holds no code of its own, and the build properties a language version may be in.
2. `Declared(List<Dependency> dependencies, List<String> modules, String buildText, List<String> files, boolean aggregator, Map<String, String> properties)`
3. [GradleBuild](GradleBuild.md), [Manifests](Manifests.md), [MavenPom](MavenPom.md), [ProjectInspector](ProjectInspector.md) and [TestSetup](TestSetup.md).
