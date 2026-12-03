# LongTermStepMemory

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermStepMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermStepMemory.java).

## The type

Gives a step's prompt what its pack's `long-term` block reads, as a DICE `Memory` over the first context the run draws on: the most important propositions listed up front and, when the block asks for it, DICE's memory tool, which searches the rest by meaning and by words. A pack without the block, or a run on no context, reads nothing.

Public surface:

- `LongTermStepMemory(PropositionRepository repository, int searchLimit)`
- `PromptRunner remember(PromptRunner runner, AgentPack pack, OperationContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `LongTermStepMemory.remember` uses `OperationContext`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. The `LongTermStepMemory` constructor takes `PropositionRepository`.

## Training

1. What is `LongTermStepMemory` responsible for?
2. Which methods does `LongTermStepMemory` expose?
3. Which project types use `LongTermStepMemory`?

### Answers

1. Gives a step's prompt what its pack's `long-term` block reads, as a DICE `Memory` over the first context the run draws on: the most important propositions listed up front and, when the block asks for it, DICE's memory tool, which searches the rest by meaning and by words.
2. `remember`.
3. [LongTermConfig](../../config/LongTermConfig.md).
