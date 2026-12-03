# DecisionProposer

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DecisionProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DecisionProposer.java).

## The type

The run's newest readiness verdict becomes a proposition that fades: it records what was decided, which matters less as the product moves on. It mentions the work it judged, so DICE weighs a later verdict on that work against it.

Public surface:

- `DecisionProposer(double importance, double decay)`
- `List<Proposition> propose(AgentProcess process, String context, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `DecisionProposer.propose` uses `AgentProcess`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. `DecisionProposer.propose` uses `Proposition`.

## Training

1. What is `DecisionProposer` responsible for?
2. Which methods does `DecisionProposer` expose?
3. Which project types use `DecisionProposer`?

### Answers

1. The run's newest readiness verdict becomes a proposition that fades: it records what was decided, which matters less as the product moves on.
2. `propose`.
3. [LongTermConfig](../../config/LongTermConfig.md).
