# LongTermRunMemory

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/LongTermRunMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/LongTermRunMemory.java).

## The type

When a run completes, proposes what it learned to each of its contexts, admits the proposals through the `MemoryAdmissionService`, runs the `Consolidator`, then sweeps the contexts: an active, unpinned proposition whose effective confidence fell below the `stale-below` setting is marked STALE. Nothing is deleted. All of it happens in one hold of each context's lock, because admission decides from what the context already holds.

Public surface:

- `LongTermRunMemory(PropositionRepository repository, List<Proposer> proposers, MemoryAdmissionService admissions, Consolidator consolidator, LongTermSettings settings, Clock clock)`
- `void completed(RunBoard board, List<ContextId> contexts)`
- `int sweep(ContextId context, Instant now)`: Marks STALE every active, unpinned proposition of `context` whose effective confidence at `now` is below the `stale-below` setting.

## Training

1. What is `LongTermRunMemory` responsible for?
2. Which methods does `LongTermRunMemory` expose?
3. What does the test `eachContextLearnsUnderItsOwnLock` cover?

### Answers

1. When a run completes, proposes what it learned to each of its contexts, admits the proposals through the `MemoryAdmissionService`, runs the `Consolidator`, then sweeps the contexts: an active, unpinned proposition whose effective confidence fell below the `stale-below` setting is marked STALE.
2. `completed`, `sweep`.
3. `eachContextLearnsUnderItsOwnLock` in [factory-core/src/test/java/com/davidparry/factory/domain/run/LongTermRunMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/LongTermRunMemoryTest.java): `LongTermRunMemory` teaches each of the run's contexts in turn, and writes a context's propositions while it holds that context's lock. Other tests in that file: `answersPeopleGaveBecomePinnedProceduralKnowledgeButCopiesAndAgentEntriesDoNot`, `aHiddenHumanAnswerIsStillProposedAndASummaryIsNot`, `theNewestVerdictBecomesAFadingEpisodicPropositionThatTheSweepMarksStaleButKeeps`, `promotingARunTwiceCountsOnceButTheSameAnswerInAnotherWorkReinforcesIt`, `aNewAnswerToTheSameQuestionSupersedesTheOldOneWhichIsKept`, `anUnsureVerdictIsNotStoredAndOnlyTheRunsContextsLearn`, `theGatesCountTheSameVerdictOnTheSameWorkAgain`, `underTheFactPolicyTheSameVerdictOnTheSameWorkCountsOnceAndTheViewIsKept`.
