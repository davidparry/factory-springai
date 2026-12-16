# Decomposition

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Decomposition.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Decomposition.java).

## The type

Where an ask's decomposition stands: whose acceptance counts, whether the split of the request is finished, whether the user confirmed it covers the request, the fingerprint of the request it was made from, and the readiness recomputed from the ask's children on every write.

Public surface:

- `Mode mode = Mode.AUTOMATIC`
- `State state = State.OPEN`
- `boolean confirmed`
- `String fingerprint = ""`
- `boolean ready`
- `Decomposition copy()`: A copy that shares nothing with this one.

Nested enum `Decomposition.Mode`: Whether acceptance is the rules' to grant or the user's.

- `AUTOMATIC`
- `INTERACTIVE`

Nested enum `Decomposition.State`: Whether the split of the request has been declared finished.

- `OPEN`
- `COMPLETE`

## Training

1. What is `Decomposition` responsible for?
2. Which methods does `Decomposition` expose?
3. Which project types use `Decomposition`?

### Answers

1. Where an ask's decomposition stands: whose acceptance counts, whether the split of the request is finished, whether the user confirmed it covers the request, the fingerprint of the request it was made from, and the readiness recomputed from the ask's children on every write.
2. `copy`.
3. [Asks](../rules/Asks.md), [Requirement](Requirement.md), [SpecJson](SpecJson.md) and [SpecWrites](../tools/SpecWrites.md).
