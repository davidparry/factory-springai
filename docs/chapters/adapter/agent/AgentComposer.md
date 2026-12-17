# AgentComposer

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentComposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentComposer.java).

## The type

Joins each classpath pack to its Java binding and has `PackAgentFactory` build the agent. A pack without a binding, or a binding without a pack, fails startup so an agent is never half-defined, and so does a check the pack or its profile requires that neither the binding's guard nor the pack's own tool contract or `human` rules enforce. An improvement pack is known, so a model override can name it, and it is not composed: it runs in the improvement workflow.

Annotations: `@Component`.

Public surface:

- `List<Agent<?, ?>> compose(List<AgentBinding<?, ?>> bindings)`: The agent of every pack and its binding, in the order of the packs' ids.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AgentComposer uses `Component` in this file.

## Training

1. What is `AgentComposer` responsible for?
2. Which methods does `AgentComposer` expose?
3. What does the test `theMemorySelectorIsComposedFirstWithoutASelectorAndThenChoosesForEveryOtherAgent` cover?

### Answers

1. Joins each classpath pack to its Java binding and has `PackAgentFactory` build the agent.
2. `compose`.
3. `theMemorySelectorIsComposedFirstWithoutASelectorAndThenChoosesForEveryOtherAgent` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentComposerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentComposerTest.java) is the first test of `AgentComposer`. It exercises the behavior named by that method: the memory selector is composed first without a selector and then chooses for every other agent. Other tests in that file: `aBindingGivenTwiceOrAPackWithoutItsBindingStopsComposition`, `eachShippedPackRequiresTheCheckOfTheGuardItsBindingCarries`, `aRequiredCheckThatNothingEnforcesStopsCompositionNamingEveryAgentAndCheck`, `aCheckTheProfileRequiresMustBeBoundToo`.
