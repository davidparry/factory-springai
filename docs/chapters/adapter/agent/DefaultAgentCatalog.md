# DefaultAgentCatalog

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/DefaultAgentCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/DefaultAgentCatalog.java).

## The type

In-process `AgentCatalog` of composed agents: the run coordinator takes each step's agent from it, and `require` hands an agent out only for the input and output types it was built with. Duplicate ids fail at construction so a mis-registered spec cannot silently replace another task.

Public surface:

- `DefaultAgentCatalog(List<Agent<?, ?>> agents)`
- `<I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType)`
- `Set<AgentId> registered()`

## Training

1. What is `DefaultAgentCatalog` responsible for?
2. Which methods does `DefaultAgentCatalog` expose?
3. What does the test `returnsTheTypedAgentRegisteredUnderAnId` cover?

### Answers

1. In-process `AgentCatalog` of composed agents: the run coordinator takes each step's agent from it, and `require` hands an agent out only for the input and output types it was built with.
2. `require`, `registered`.
3. `returnsTheTypedAgentRegisteredUnderAnId` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/DefaultAgentCatalogTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/DefaultAgentCatalogTest.java) is the first test of `DefaultAgentCatalog`. It exercises the behavior named by that method: returns the typed agent registered under an id. Other tests in that file: `refusesATypeMismatchAndAnUnknownId`, `refusesTwoAgentsWithTheSameId`.
