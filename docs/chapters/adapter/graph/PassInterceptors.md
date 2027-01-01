# PassInterceptors

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/PassInterceptors.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/PassInterceptors.java).

## The type

What runs around each node of a pass, from the outermost in: ownership and the kill switch, a step's limits, and compaction after a step. None of them asks a person; the routes and nodes do.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. PassInterceptors uses `ExecutionContext` in this file.
- **Spring AI graphs.** Typed graphs of nodes and edges. Each node has an input and an output type, and the edges out of a node are tested in the order they were added. Spring AI Agent walks them. PassInterceptors uses `Node` in this file.

## Training

1. What is `PassInterceptors` responsible for?
2. Where does `PassInterceptors` live?
3. Which project types use `PassInterceptors`?

### Answers

1. What runs around each node of a pass, from the outermost in: ownership and the kill switch, a step's limits, and compaction after a step.
2. `factory-core/src/main/java/com/davidparry/factory/adapter/graph/PassInterceptors.java`.
3. [GraphRunDriver](GraphRunDriver.md).
