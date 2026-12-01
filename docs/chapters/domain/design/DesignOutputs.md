# DesignOutputs

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignOutputs.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignOutputs.java).

## The type

What the design guards read from the board: a step's newest successful output, and a draft's ids.

Package-private and protected members:

- `static <T> T newest(BoardView board, MemoryCodec codec, AgentId agent, Class<T> type)`: The output of `agent`'s newest successful attempt on `board`, or null if it has none.
- `static Set<String> cited(ComponentDraft draft)`: Every requirement id a component of `draft` cites.

## Training

1. What is `DesignOutputs` responsible for?
2. Which package-private or protected methods does `DesignOutputs` declare?
3. Which project types use `DesignOutputs`?

### Answers

1. What the design guards read from the board: a step's newest successful output, and a draft's ids.
2. `newest`, `cited`.
3. [TaskPlanGuard](TaskPlanGuard.md) and [TraceabilityGuard](TraceabilityGuard.md).
