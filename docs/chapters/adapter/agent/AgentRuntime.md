# AgentRuntime

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRuntime.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRuntime.java).

## The type

What every agent's calls share besides the agent's spec and models: the context settings, the observer that watches each call, the `composer` that builds each call's memory pack, the `router` that orders an agent's models and decides when a call moves to the next one, and the `screen` that reads each tool's result before the model does.

Public surface:

- `AgentRuntime(ContextSettings settings, AgentObserver observer, MemoryComposer composer, ModelRouter router, PromptScreen screen)`
- `AgentRuntime(ContextSettings settings, AgentObserver observer, MemoryComposer composer, ModelRouter router)`: A runtime whose screen looks only for instruction overrides from its fixed list.

## Training

1. What is `AgentRuntime` responsible for?
2. How is a `AgentRuntime` constructed?
3. Which project types use `AgentRuntime`?

### Answers

1. What every agent's calls share besides the agent's spec and models: the context settings, the observer that watches each call, the `composer` that builds each call's memory pack, the `router` that orders an agent's models and decides when a call moves to the next one, and the `screen` that reads each tool's result before the model does.
2. `AgentRuntime(ContextSettings settings, AgentObserver observer, MemoryComposer composer, ModelRouter router, PromptScreen screen)`
3. [ModelFailover](ModelFailover.md), [PackAgent](PackAgent.md) and [PackAgentFactory](PackAgentFactory.md).
