# ComputedAgent

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ComputedAgent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ComputedAgent.java).

## The type

An agent whose reply code computes. Its guard and its board write are those of any agent.

Public surface:

- `AgentId id()`
- `Class<I> inputType()`
- `Class<O> outputType()`
- `O run(I input, AgentSession session)`

## Training

1. What is `ComputedAgent` responsible for?
2. Which methods does `ComputedAgent` expose?
3. Which project types use `ComputedAgent`?

### Answers

1. An agent whose reply code computes.
2. `id`, `inputType`, `outputType`, `run`.
3. [PackAgentFactory](PackAgentFactory.md).
