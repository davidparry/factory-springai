# AgentCatalog

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentCatalog.java).

## The type

Looks up a typed agent by id. The catalog is how orchestration asks for a task without knowing how that task is wired.

Public surface:

- `<I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType)`: The agent registered as `id`, failing when there is none or its types differ.
- `Set<AgentId> registered()`: The ids of every registered agent.

Implemented by [DefaultAgentCatalog](../../adapter/agent/DefaultAgentCatalog.md).

## Training

1. What is `AgentCatalog` responsible for?
2. Which methods does `AgentCatalog` expose?
3. Which classes implement `AgentCatalog`?

### Answers

1. Looks up a typed agent by id.
2. `require`, `registered`.
3. `DefaultAgentCatalog`.
