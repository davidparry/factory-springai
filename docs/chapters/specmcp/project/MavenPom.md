# MavenPom

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/MavenPom.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/MavenPom.java).

## The type

One `pom.xml`: its parent, properties, dependencies, managed dependencies and modules. A module reads the properties and dependencies of the build root's POM beneath its own, which is how a reactor whose root is also the parent shares them.

Public surface:

- `MavenPom(String version, String packaging, Parent parent, Map<String, String> properties, List<Dependency> dependencies, List<Dependency> managed, List<String> modules)`

## Training

1. What is `MavenPom` responsible for?
2. How is a `MavenPom` constructed?
3. What does the test `aPomIsReadWithoutItsDoctypeOrNamespace` cover?

### Answers

1. One `pom.xml`: its parent, properties, dependencies, managed dependencies and modules.
2. `MavenPom(String version, String packaging, Parent parent, Map<String, String> properties, List<Dependency> dependencies, List<Dependency> managed, List<String> modules)`
3. `aPomIsReadWithoutItsDoctypeOrNamespace` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/MavenPomTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/MavenPomTest.java) is the first test of `MavenPom`. It exercises the behavior named by that method: a pom is read without its doctype or namespace. Other tests in that file: `aModuleReadsTheBuildRootsPropertiesPlatformsAndDependenciesBeneathItsOwn`, `aPomWithoutAParentNamesItsOwnDependencyManagementAndABrokenPomDeclaresNothing`, `aPropertyIsPutInWhereTheBuildDefinesIt`.
