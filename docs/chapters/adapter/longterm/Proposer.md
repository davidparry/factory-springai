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

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `Proposer`: `AgentProcess` in `propose`.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `Proposer`: `Proposition` in `propose`.

## Training

1. What is `Proposer` responsible for?
2. Which methods does `Proposer` expose?
3. Which classes implement `Proposer`?
4. Which Embabel pieces does `Proposer` use, and where?

### Answers

1. What a completed run offers one of its contexts' long-term memory.
2. `propose`.
3. `AnswerProposer`, `DecisionProposer`.
4. Embabel platform and processes: `AgentProcess` in `propose`. DICE propositions: `Proposition` in `propose`.
