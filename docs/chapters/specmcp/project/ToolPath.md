# ToolPath

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/ToolPath.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/ToolPath.java).

## The type

Where a command a build needs is installed: on the `PATH` a run gets, or in the `bin` of the JDK its `JAVA_HOME` names. Only an executable regular file counts, and nothing is started to find it.

Public surface:

- `ToolPath(Map<String, String> environment)`
- `Optional<Path> find(String name)`: The executable `name`, the first one found.

## Training

1. What is `ToolPath` responsible for?
2. Which methods does `ToolPath` expose?
3. Which project types use `ToolPath`?

### Answers

1. Where a command a build needs is installed: on the `PATH` a run gets, or in the `bin` of the JDK its `JAVA_HOME` names.
2. `find`.
3. [ProjectInspector](ProjectInspector.md) and [TestRunner](runner/TestRunner.md).
