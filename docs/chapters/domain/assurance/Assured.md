# Assured

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Assured.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Assured.java).

## The type

The mark a run started under assurance carries on its board. A run without it, such as one that was already waiting before assurance was turned on, keeps the route it started on.

Public surface:

- `Assured(int version)`
- `Assured CURRENT = new Assured(1)`

## Training

1. What is `Assured` responsible for?
2. How is a `Assured` constructed?
3. Which project types use `Assured`?

### Answers

1. The mark a run started under assurance carries on its board.
2. `Assured(int version)`
3. [Assurance](../../adapter/assurance/Assurance.md) and [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md).
