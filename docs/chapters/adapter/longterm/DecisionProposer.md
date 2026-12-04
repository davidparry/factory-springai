# DecisionProposer

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DecisionProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/DecisionProposer.java).

## The type

The run's newest readiness verdict becomes a proposition that fades: it records what was decided, which matters less as the product moves on. It mentions the work it judged, so DICE weighs a later verdict on that work against it.

Public surface:

- `DecisionProposer(double importance, double decay)`
- `List<Proposition> propose(AgentProcess process, String context, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `DecisionProposer`: `AgentProcess` in `propose`.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `DecisionProposer`: `EntityMention`, `MentionRole`, `Proposition` and `PropositionStatus` in `propose`.

## Training

1. What is `DecisionProposer` responsible for?
2. Which methods does `DecisionProposer` expose?
3. Which project types use `DecisionProposer`?
4. Which Embabel pieces does `DecisionProposer` use, and where?

### Answers

1. The run's newest readiness verdict becomes a proposition that fades: it records what was decided, which matters less as the product moves on.
2. `propose`.
3. [LongTermConfig](../../config/LongTermConfig.md).
4. Embabel platform and processes: `AgentProcess` in `propose`. DICE propositions: `EntityMention`, `MentionRole`, `Proposition` and `PropositionStatus` in `propose`.
