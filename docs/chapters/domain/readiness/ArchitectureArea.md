# ArchitectureArea

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureArea.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureArea.java).

## The type

One piece of a repository a later agent can ask for: a build module, a source root, or a directory split out of a module whose excerpt would not fit. `sourceHash` is the SHA-256 of that area's files, so a later run refreshes only an area whose files changed.

Public surface:

- `ArchitectureArea(String id, String line, String sourceHash)`

## Training

1. What is `ArchitectureArea` responsible for?
2. How is a `ArchitectureArea` constructed?
3. Which project types use `ArchitectureArea`?

### Answers

1. One piece of a repository a later agent can ask for: a build module, a source root, or a directory split out of a module whose excerpt would not fit.
2. `ArchitectureArea(String id, String line, String sourceHash)`
3. [ArchitectureLayout](ArchitectureLayout.md), [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md), [ArchitectureRecord](ArchitectureRecord.md) and [ArchitectureSurveys](../../adapter/readiness/ArchitectureSurveys.md).
