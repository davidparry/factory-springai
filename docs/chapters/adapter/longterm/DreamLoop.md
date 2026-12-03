# DreamLoop

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DreamLoop.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DreamLoop.java).

## The type

DICE's dream loop over long-term memory: the passes its orchestrator holds, run on a context once enough has changed there since its last cycle. A pass that fails does not stop the others.

Public surface:

- `DreamLoop(DreamLoopOrchestrator orchestrator)`
- `void consolidate(String context)`: Runs a cycle on `context` when enough has changed in it.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. The `DreamLoop` constructor takes `DreamLoopOrchestrator`.

## Training

1. What is `DreamLoop` responsible for?
2. Which methods does `DreamLoop` expose?
3. What does the test `aCycleThatFailsFailsWithWhatFailedIt` cover?

### Answers

1. DICE's dream loop over long-term memory: the passes its orchestrator holds, run on a context once enough has changed there since its last cycle.
2. `consolidate`.
3. `aCycleThatFailsFailsWithWhatFailedIt` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/DreamLoopTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/DreamLoopTest.java) is the first test of `DreamLoop`. It exercises the behavior named by that method: a cycle that fails fails with what failed it. Other tests in that file: `aCycleThatFailsWithACheckedExceptionNamesTheContext`.
