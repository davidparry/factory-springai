# FactoryGraph

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/FactoryGraph.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/FactoryGraph.java).

## The type

The graph a run's pass walks. It has a step node for each agent, from `architecture.survey` to `architecture.delivery-review`, and nodes that wait for answers, wait for a person, handle a run running out of clarification, design review or review rounds, escalate, and complete the run. The design review's and the review's rounds are moves back to an earlier step node, which `FactoryRoute` reads from the board like any other. The start, each step node, `rounds-exhausted` and each wait have an edge to every one of those nodes, and `FactoryRoute`, after the `HumanGate`, picks the one the board calls for, so a pass resumed after any node goes where the board says. The first edge out of a node reads the board, and the others test that route.

Package-private and protected members:

- `String ASK_ANSWERS = "ask-answers"`
- `String ASK_PERSON = "ask-person"`
- `Set<String> PREPARING = Set.of(ASK_ANSWERS, ASK_PERSON)`: The nodes whose checkpoint a run waiting for a person, or for answers, resumes at.
- `static Graph<String, String> of(RunPass pass)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. FactoryGraph uses `AgentNodes` in this file.
- **Spring AI graphs.** Typed graphs of nodes and edges. Each node has an input and an output type, and the edges out of a node are tested in the order they were added. Spring AI Agent walks them. FactoryGraph uses `Graph` in this file.

## Training

1. What is `FactoryGraph` responsible for?
2. Which package-private or protected methods does `FactoryGraph` declare?
3. Which project types use `FactoryGraph`?

### Answers

1. The graph a run's pass walks.
2. `of`.
3. [GraphRunDriver](GraphRunDriver.md) and [RunPass](RunPass.md).
