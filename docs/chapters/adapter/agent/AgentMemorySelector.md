# AgentMemorySelector

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentMemorySelector.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentMemorySelector.java).

## The type

Asks the `memory-selector` agent, on the decision model, which of the entries that overflow another agent's budget go into that agent's prompt.

Public surface:

- `AgentMemorySelector(Agent<MemorySelectionRequest, ContextSelection> selector)`
- `Optional<ContextSelection> select(AgentId agent, String task, List<ContextCandidate> candidates, int room)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. AgentMemorySelector uses `Logger` in this file.

## Training

1. What is `AgentMemorySelector` responsible for?
2. Which methods does `AgentMemorySelector` expose?
3. What does the test `anAcceptableChoiceIsReturnedAndTheSelectorSawTheCandidates` cover?

### Answers

1. Asks the `memory-selector` agent, on the decision model, which of the entries that overflow another agent's budget go into that agent's prompt.
2. `select`.
3. `anAcceptableChoiceIsReturnedAndTheSelectorSawTheCandidates` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentMemorySelectorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentMemorySelectorTest.java) is the first test of `AgentMemorySelector`. It exercises the behavior named by that method: an acceptable choice is returned and the selector saw the candidates. Other tests in that file: `aChoiceTheGuardRefusesIsNoOpinion`, `aFailingSelectorIsNoOpinion`.
