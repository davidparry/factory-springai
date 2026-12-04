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
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `LongTermLearning`: `AgentProcess` in `learned`.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `LongTermLearning`: `Proposition` in `learned`, `revised` and `saved`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `LongTermLearning`: `PropositionRepository` in `repository` and the constructor.
- **DICE revision.** Weighs each new proposition against what its context already holds. LongTermLearning asks DICE's LlmPropositionReviser, on the dice-revision role, and saves what each RevisionResult leaves: a new proposition, a merge, a reinforcement, a generalization, or a contradiction that lowers the original's confidence. When revision fails, the propositions are saved as they were offered. In `LongTermLearning`: `PropositionReviser` in `reviser` and the constructor; `RevisionResult` in `saved`.

## Training

1. What is `LongTermLearning` responsible for?
2. Which methods does `LongTermLearning` expose?
3. What does the test `aRunWithoutAStartLeavesNothing` cover?
4. Which Embabel pieces does `LongTermLearning` use, and where?

### Answers

1. Leaves what a completed run learned in each context it ran on.
2. `learned`.
3. `aRunWithoutAStartLeavesNothing` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermLearningTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermLearningTest.java) is the first test of `LongTermLearning`. It exercises the behavior named by that method: a run without a start leaves nothing. Other tests in that file: `aContextNothingIsOfferedToIsLeftAlone`, `whatRevisionReturnsIsSavedAndTheContradictedPropositionGoesBackToo`, `propositionsRevisionFailsOnAreSavedAsTheyWereOffered`.
4. Embabel platform and processes: `AgentProcess` in `learned`. DICE propositions: `Proposition` in `learned`, `revised` and `saved`. DICE proposition repository: `PropositionRepository` in `repository` and the constructor. DICE revision: `PropositionReviser` in `reviser` and the constructor; `RevisionResult` in `saved`.
