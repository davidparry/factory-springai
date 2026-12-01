# DecisionProposer

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/DecisionProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/DecisionProposer.java).

## The type

The work's newest readiness verdict becomes an EPISODIC proposition that fades: it records what was decided, which matters less as the product moves on. Its subject is the work, so a later verdict on the same work supersedes it.

Public surface:

- `DecisionProposer(LongTermSettings settings)`
- `List<Proposition> propose(BoardView board, ContextId context, Instant now)`

## Training

1. What is `DecisionProposer` responsible for?
2. Which methods does `DecisionProposer` expose?
3. What does the test `theNewestVerdictBecomesAFadingEpisodicPropositionThatTheSweepMarksStaleButKeeps` cover?

### Answers

1. The work's newest readiness verdict becomes an EPISODIC proposition that fades: it records what was decided, which matters less as the product moves on.
2. `propose`.
3. `theNewestVerdictBecomesAFadingEpisodicPropositionThatTheSweepMarksStaleButKeeps` in [factory-core/src/test/java/com/davidparry/factory/domain/run/LongTermRunMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/LongTermRunMemoryTest.java): `DecisionProposer` turns only the newest readiness verdict into an episodic proposition that fades; twenty days later the sweep marks it stale and keeps it.
