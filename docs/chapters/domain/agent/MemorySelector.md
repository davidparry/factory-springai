# MemorySelector

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemorySelector.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemorySelector.java).

## The type

Chooses which overflowing memory goes into a prompt. Asked only when the eligible memory does not fit; empty means "no opinion", and the planner falls back to its deterministic fill.

Annotations: `@FunctionalInterface`.

Public surface:

- `Optional<ContextSelection> select(AgentId agent, String task, List<ContextCandidate> candidates, int room)`: Chooses which of `candidates` go in within `room` tokens, or returns empty to leave the choice to the deterministic fill.
- `static MemorySelector none()`: A selector with no opinion, so the planner always uses its deterministic fill.

Implemented by [AgentMemorySelector](../../adapter/agent/AgentMemorySelector.md).

## Training

1. What is `MemorySelector` responsible for?
2. Which methods does `MemorySelector` expose?
3. Which classes implement `MemorySelector`?

### Answers

1. Chooses which overflowing memory goes into a prompt.
2. `select`, `none`.
3. `AgentMemorySelector`.
