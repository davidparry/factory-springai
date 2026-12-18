# Processes

Package `com.davidparry.factory.specmcp.project.runner`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Processes.java](../../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Processes.java).

## The type

How a test run's process is started. The system's starts it with exactly the environment given, its error output merged into its output, and its input, output and error on pipes of their own, so the child never reads or writes the standard streams the protocol is carried on.

Annotations: `@FunctionalInterface`.

Public surface:

- `Process start(List<String> command, Path directory, Map<String, String> environment)`: Start `command` in `directory` with `environment` and nothing else.
- `static Processes system()`: The processes of the operating system.

## Training

1. What is `Processes` responsible for?
2. Which methods does `Processes` expose?
3. Which project types use `Processes`?

### Answers

1. How a test run's process is started.
2. `start`, `system`.
3. [SpecTools](../../tools/SpecTools.md) and [TestRunner](TestRunner.md).
