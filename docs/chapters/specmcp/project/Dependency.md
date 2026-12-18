# Dependency

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Dependency.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Dependency.java).

## The type

One dependency a unit declares: its coordinate (`group:artifact` on the JVM, the package name elsewhere), its scope or configuration, its version when the declaration gives one, and what manages it otherwise. A Maven parent and an imported BOM are dependencies too, of scope `parent` and `import`, since they are what a platform is recognized by.

Public surface:

- `Dependency(String coordinate, String scope, String version, String via)`

## Training

1. What is `Dependency` responsible for?
2. How is a `Dependency` constructed?
3. Which project types use `Dependency`?

### Answers

1. One dependency a unit declares: its coordinate (`group:artifact` on the JVM, the package name elsewhere), its scope or configuration, its version when the declaration gives one, and what manages it otherwise.
2. `Dependency(String coordinate, String scope, String version, String via)`
3. [Declared](Declared.md), [GradleBuild](GradleBuild.md), [Manifests](Manifests.md), [MavenPom](MavenPom.md) and [ProjectInspector](ProjectInspector.md).
