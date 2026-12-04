# AnswerProposer

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/AnswerProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/AnswerProposer.java).

## The type

Each answer a person gave the run becomes a pinned proposition with full confidence: it is how things are done here until someone answers differently. It mentions the question it answers, written `Q: ... A: ...`, so DICE weighs a later answer to that question against it.

Public surface:

- `AnswerProposer(double importance)`
- `List<Proposition> propose(AgentProcess process, String context, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `AnswerProposer`: `AgentProcess` in `propose`.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `AnswerProposer`: `EntityMention` and `MentionRole` in `mention`; `Proposition` and `PropositionStatus` in `propose`.

## Training

1. What is `AnswerProposer` responsible for?
2. Which methods does `AnswerProposer` expose?
3. Which project types use `AnswerProposer`?
4. Which Embabel pieces does `AnswerProposer` use, and where?

### Answers

1. Each answer a person gave the run becomes a pinned proposition with full confidence: it is how things are done here until someone answers differently.
2. `propose`.
3. [LongTermConfig](../../config/LongTermConfig.md).
4. Embabel platform and processes: `AgentProcess` in `propose`. DICE propositions: `EntityMention` and `MentionRole` in `mention`; `Proposition` and `PropositionStatus` in `propose`.
