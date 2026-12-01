# MemorySelectionRequest

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemorySelectionRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemorySelectionRequest.java).

## The type

What the memory selector is shown: whose prompt it is choosing for, that agent's task, how many tokens the choice may use, and one line per candidate. Never the candidates' full text: the selection call has to stay small next to the call it is choosing for.

Public surface:

- `MemorySelectionRequest(AgentId agent, String task, List<ContextCandidate> candidates, int room)`
- `String render()`: The selector's user message.

## Training

1. What is `MemorySelectionRequest` responsible for?
2. Which methods does `MemorySelectionRequest` expose?
3. What does the test `showsTheTaskTheRoomAndOneLinePerCandidate` cover?

### Answers

1. What the memory selector is shown: whose prompt it is choosing for, that agent's task, how many tokens the choice may use, and one line per candidate.
2. `render`.
3. `showsTheTaskTheRoomAndOneLinePerCandidate` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/MemorySelectionRequestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/MemorySelectionRequestTest.java) is the first test of `MemorySelectionRequest`. It exercises the behavior named by that method: shows the task the room and one line per candidate. Other tests in that file: `aLongTaskIsCutSoTheSelectionCallStaysSmall`.
