# Wire

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Wire.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Wire.java).

## The type

An enum whose constants a spec file holds as their names in lower case.

Public surface:

- `String name()`: The constant's name.
- `default String wire()`: The constant as a spec file holds it.

Implemented by [Acceptance.By](Acceptance.md), [Decomposition.Mode](Decomposition.md), [Decomposition.State](Decomposition.md) and [Proposal.Status](Proposal.md).

## Training

1. What is `Wire` responsible for?
2. Which methods does `Wire` expose?
3. Which classes implement `Wire`?

### Answers

1. An enum whose constants a spec file holds as their names in lower case.
2. `name`, `wire`.
3. `Acceptance.By`, `Decomposition.Mode`, `Decomposition.State`, `Proposal.Status`.
