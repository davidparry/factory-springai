# ProjectCatalog

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ProjectCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ProjectCatalog.java).

## The type

The project URLs mapped to the client id of a board's work. Empty when the work has no client id, or the client server returns no project URL.

Annotations: `@FunctionalInterface`.

Public surface:

- `List<Found> projects(BoardView board)`

Implemented by [SessionRepositories](SessionRepositories.md).

## Training

1. What is `ProjectCatalog` responsible for?
2. Which methods does `ProjectCatalog` expose?
3. Which classes implement `ProjectCatalog`?

### Answers

1. The project URLs mapped to the client id of a board's work.
2. `projects`.
3. `SessionRepositories`.
