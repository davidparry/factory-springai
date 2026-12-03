# LongTermLearning

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermLearning.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermLearning.java).

## The type

Leaves what a completed run learned in each context it ran on. What the proposers offer is revised by DICE against what the context already holds, so a proposition that repeats an earlier one reinforces it, one that refines it is merged with it, and one that contradicts it lowers its confidence; what revision returns is saved. DICE's dream loop then consolidates the context once enough has changed in it. When revision fails, the propositions are saved as they were offered.

Public surface:

- `String ROLE = "dice-revision"`: The model role DICE revises and abstracts propositions on.
- `LongTermLearning(PropositionRepository repository, List<Proposer> proposers, PropositionReviser reviser, DreamLoop dreamLoop, Clock clock)`
- `void learned(AgentProcess process)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. LongTermLearning uses `Logger` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `LongTermLearning.learned` uses `AgentProcess`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. The `LongTermLearning` constructor takes `PropositionRepository`.

## Training

1. What is `LongTermLearning` responsible for?
2. Which methods does `LongTermLearning` expose?
3. What does the test `aRunWithoutAStartLeavesNothing` cover?

### Answers

1. Leaves what a completed run learned in each context it ran on.
2. `learned`.
3. `aRunWithoutAStartLeavesNothing` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermLearningTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermLearningTest.java) is the first test of `LongTermLearning`. It exercises the behavior named by that method: a run without a start leaves nothing. Other tests in that file: `aContextNothingIsOfferedToIsLeftAlone`, `whatRevisionReturnsIsSavedAndTheContradictedPropositionGoesBackToo`, `propositionsRevisionFailsOnAreSavedAsTheyWereOffered`.
