# BackendNotPackagedException

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendNotPackagedException.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendNotPackagedException.java).

## The type

A setting names a backend no packaged module provides for it.

Public surface:

- `String description()`: Which setting names which backend, and what is packaged instead.
- `String action()`: How to fix it: the module to build in, or the backends to choose from.

## Training

1. What is `BackendNotPackagedException` responsible for?
2. Which methods does `BackendNotPackagedException` expose?
3. Which project types use `BackendNotPackagedException`?

### Answers

1. A setting names a backend no packaged module provides for it.
2. `description`, `action`.
3. [BackendCheck](BackendCheck.md) and [BackendNotPackagedFailureAnalyzer](BackendNotPackagedFailureAnalyzer.md).
