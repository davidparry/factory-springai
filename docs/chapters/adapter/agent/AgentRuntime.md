# AgentRuntime

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRuntime.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRuntime.java).

## The type

What every agent's calls share besides the agent's spec and models: the context settings, the observer that watches each call, long-term memory, and the `router` that orders an agent's models and decides when a call moves to the next one.

Public surface:

- `AgentRuntime(ContextSettings settings, AgentObserver observer, LongTermMemory longTerm, ModelRouter router)`

## Training

1. What is `AgentRuntime` responsible for?
2. How is a `AgentRuntime` constructed?
3. Which project types use `AgentRuntime`?

### Answers

1. What every agent's calls share besides the agent's spec and models: the context settings, the observer that watches each call, long-term memory, and the `router` that orders an agent's models and decides when a call moves to the next one.
2. `AgentRuntime(ContextSettings settings, AgentObserver observer, LongTermMemory longTerm, ModelRouter router)`
3. [ChatClientAgent](ChatClientAgent.md), [ChatClientAgentFactory](ChatClientAgentFactory.md) and [ModelFailover](ModelFailover.md).
