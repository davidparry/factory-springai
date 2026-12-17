# DecisionProposer

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/DecisionProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/DecisionProposer.java).

## The type

The work's newest readiness verdict becomes an EPISODIC proposition that fades: it records what was decided, which matters less as the product moves on. Its subject is the work, so a later verdict on the same work supersedes it. It is an `Authority.AGENT_OBSERVATION`, and every verdict one agent gives on one work shares an origin group, so judging the same work again is not independent evidence.

Public surface:

- `DecisionProposer(LongTermSettings settings)`
- `List<Proposition> propose(BoardView board, ContextId context, Instant now)`

## Training

1. What is `DecisionProposer` responsible for?
2. Which methods does `DecisionProposer` expose?
3. What does the test `theAgentsNewestVerdictIsProposedPastOneSomeoneElseWrote` cover?

### Answers

1. The work's newest readiness verdict becomes an EPISODIC proposition that fades: it records what was decided, which matters less as the product moves on.
2. `propose`.
3. `theAgentsNewestVerdictIsProposedPastOneSomeoneElseWrote` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/DecisionProposerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/DecisionProposerTest.java): Every verdict the judge gives on one work shares one origin group, so a repeat adds no independent evidence. Other tests in that file: `aVerdictNoAgentWroteIsNotADecision`.
