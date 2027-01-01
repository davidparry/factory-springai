# Agent

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/Agent.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/Agent.java).

## The type

Connector for one highly specific task: typed input in, typed output out. A run's driver looks up each step's agent in the `AgentCatalog`.

Public surface:

- `AgentId id()`: The id the agent is registered under, which its pack and its binding share.
- `Class<I> inputType()`: The type `run` takes; the catalog checks it on lookup.
- `Class<O> outputType()`: The type `run` returns; the catalog checks it on lookup.
- `O run(I input, AgentSession session)`: Runs the task on `input` for the session's work, writes the gated memories and returns the verified output.

Implemented by [ComputedAgent](../../adapter/agent/ComputedAgent.md) and [PackAgent](../../adapter/agent/PackAgent.md).

## Training

1. What is `Agent` responsible for?
2. Which methods does `Agent` expose?
3. Which classes implement `Agent`?

### Answers

1. Connector for one highly specific task: typed input in, typed output out.
2. `id`, `inputType`, `outputType`, `run`.
3. `ComputedAgent`, `PackAgent`.
