# Producer

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/Producer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/Producer.java).

## The type

Who put an entry on the board: an agent, a named system source such as the run intake or the board compactor, or a human.

Public surface:

- `Producer(Kind kind, String name)`
- `static Producer agent(String agentId)`
- `static Producer source(String name)`
- `static Producer human()`
- `String toString()`

Nested enum `Producer.Kind`:

- `AGENT`
- `SOURCE`
- `HUMAN`

## Training

1. What is `Producer` responsible for?
2. Which methods does `Producer` expose?
3. Which project types use `Producer`?

### Answers

1. Who put an entry on the board: an agent, a named system source such as the run intake or the board compactor, or a human.
2. `agent`, `source`, `human`, `toString`.
3. [AnswerProposer](../longterm/AnswerProposer.md), [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md), [BoardCheckpointStore](../../adapter/graph/BoardCheckpointStore.md), [BoardCompactor](BoardCompactor.md), [BoardEventsContract](../../contract/BoardEventsContract.md), [BoardView](BoardView.md), [BoardWriter](../../adapter/agent/BoardWriter.md), [CheckpointStoreContract](../../contract/CheckpointStoreContract.md) and 28 more.
