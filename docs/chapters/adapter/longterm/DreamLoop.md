# DreamLoop

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DreamLoop.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DreamLoop.java).

## The type

DICE's dream loop over long-term memory: the passes its orchestrator holds, run on a context once enough has changed there since its last cycle. A pass that fails does not stop the others.

Public surface:

- `DreamLoop(DreamLoopOrchestrator orchestrator)`
- `void consolidate(String context)`: Runs a cycle on `context` when enough has changed in it.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **DICE dream loop.** Consolidates a context's long-term memory once enough has changed there. Its passes abstract many propositions into fewer summaries, resolve contradictions and mark faded propositions stale; DreamLoop runs DICE's orchestrator over each context a completed run learned in. In `DreamLoop`: `DreamLoopOrchestrator` in `orchestrator`, the constructor and `consolidate`.

## Training

1. What is `DreamLoop` responsible for?
2. Which methods does `DreamLoop` expose?
3. What does the test `aCycleThatFailsFailsWithWhatFailedIt` cover?
4. Which Embabel pieces does `DreamLoop` use, and where?

### Answers

1. DICE's dream loop over long-term memory: the passes its orchestrator holds, run on a context once enough has changed there since its last cycle.
2. `consolidate`.
3. `aCycleThatFailsFailsWithWhatFailedIt` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/DreamLoopTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/DreamLoopTest.java) is the first test of `DreamLoop`. It exercises the behavior named by that method: a cycle that fails fails with what failed it. Other tests in that file: `aCycleThatFailsWithACheckedExceptionNamesTheContext`.
4. DICE dream loop: `DreamLoopOrchestrator` in `orchestrator`, the constructor and `consolidate`.
