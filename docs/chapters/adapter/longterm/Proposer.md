# Proposer

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/Proposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/Proposer.java).

## The type

What a completed run offers one of its contexts' long-term memory.

Annotations: `@FunctionalInterface`.

Public surface:

- `List<Proposition> propose(AgentProcess process, String context, Instant now)`: The propositions `process` offers `context`, stated at `now` and not yet saved.

Implemented by [AnswerProposer](AnswerProposer.md) and [DecisionProposer](DecisionProposer.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `Proposer.propose` uses `AgentProcess`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. `Proposer.propose` uses `Proposition`.

## Training

1. What is `Proposer` responsible for?
2. Which methods does `Proposer` expose?
3. Which classes implement `Proposer`?

### Answers

1. What a completed run offers one of its contexts' long-term memory.
2. `propose`.
3. `AnswerProposer`, `DecisionProposer`.
