# RequirementsOutcome

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsOutcome.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsOutcome.java).

## The type

What happens when a requirements verdict is READY. The accepted requirements are kept for the application, in long-term memory and in the requirements file the next stage reads.

Public surface:

- `void accepted(BoardView board, List<ContextId> contexts)`: Records `board`'s accepted requirements for `contexts` and for the application.
- `static RequirementsOutcome none()`: Records nothing.

Implemented by [FolderRequirements](../../adapter/readiness/FolderRequirements.md).

## Training

1. What is `RequirementsOutcome` responsible for?
2. Which methods does `RequirementsOutcome` expose?
3. Which classes implement `RequirementsOutcome`?

### Answers

1. What happens when a requirements verdict is READY.
2. `accepted`, `none`.
3. `FolderRequirements`.
