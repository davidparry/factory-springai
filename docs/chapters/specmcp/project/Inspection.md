# Inspection

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Inspection.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Inspection.java).

## The type

What `project_inspect` found at a root: the units, whether the root is a git checkout and on which branch, and a fingerprint of every build file read, which changes whenever a build file does.

Public surface:

- `Inspection(String root, String fingerprint, boolean repository, String branch, List<Unit> units)`
- `Unit unit(String id)`: The unit with `id`; a refusal names the units there are.
- `Optional<Unit> find(String id)`: The unit with `id`, if there is one.
- `String nextStep()`: What to do with what was found.
- `Map<String, Object> tree()`: The inspection as `project_inspect` reports it.

## Training

1. What is `Inspection` responsible for?
2. Which methods does `Inspection` expose?
3. Which project types use `Inspection`?

### Answers

1. What `project_inspect` found at a root: the units, whether the root is a git checkout and on which branch, and a fingerprint of every build file read, which changes whenever a build file does.
2. `unit`, `find`, `nextStep`, `tree`.
3. [ProjectInspector](ProjectInspector.md), [ProjectReads](../tools/ProjectReads.md) and [ProjectWrites](../tools/ProjectWrites.md).
