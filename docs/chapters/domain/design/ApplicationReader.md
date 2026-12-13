# ApplicationReader

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationReader.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationReader.java).

## The type

Reads the application a run points at. The graph asks this port and does not open the tree itself. `NONE` reports that the tree was not read, which is what a pass uses until a reader is configured.

Public surface:

- `ApplicationRead read(String locator)`
- `ApplicationReader NONE = locator -> ApplicationRead.waiting("The application was not read")`: A reader that never opens a tree.

## Training

1. What is `ApplicationReader` responsible for?
2. Which methods does `ApplicationReader` expose?
3. Which project types use `ApplicationReader`?

### Answers

1. Reads the application a run points at.
2. `read`.
3. [ApplicationSources](../../adapter/readiness/ApplicationSources.md) and [GraphRunDriver](../../adapter/graph/GraphRunDriver.md).
